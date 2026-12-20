package org.example.hw2;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tasks;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.schema-locations=file:db/01_users.sql,classpath:projects-h2.sql,file:db/03_tasks_assignees.sql",
        "spring.sql.init.data-locations=file:db/04_seed_users.sql"
})
@AutoConfigureMockMvc
@Sql(
        statements = {
                "DELETE FROM tasks",
                "DELETE FROM stages",
                "DELETE FROM projects"
        },
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
)
class TaskTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    private static final String CREATE =
            "/api/stages/s/tasks";
    private static final String BODY = """
            {
                "name":" 走访调研 ",
                "description":"调查校园需求",
                "weeks":[5,4],
                "assignees":[
                    {
                        "personId":"student-1",
                        "goal":"负责访谈"
                    },
                    {
                        "personId":"student-2",
                        "goal":"整理问卷"
                    }
                ]
            }
            """;
    private MockHttpSession session(String id) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", id);
        return session;
    }
    @BeforeEach
    void prepareData() {
        jdbc.update("""
                INSERT INTO projects
                (id,name,description,leader_id)
                VALUES ('p','测试项目','','teacher-1')
                """);
        jdbc.update("""
                INSERT INTO stages
                (id,name,description,project_id,
                created_by,student_leader_id)
                VALUES
                ('s','测试阶段','','p',
                'teacher-1','student-1')
                """);
    }
    private String createTask() throws Exception {
        mvc.perform(post(CREATE).session(session("student-1")).contentType("application/json").content(BODY)).andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("走访调研")).andExpect(jsonPath("$.weeks[0]").value(4)).andExpect(jsonPath("$.weeks[1]").value(5)).andExpect(jsonPath("$.assignees.length()").value(2)).andExpect(jsonPath("$.assignees[0].progress").value(0));
        return "/api/tasks/" + jdbc.queryForObject("SELECT id FROM tasks", String.class);
    }
    @Test
    void createTaskSuccess() throws Exception {
        createTask();
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM tasks", Integer.class));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM task_assignees", Integer.class));
    }
    @Test
    void projectDetail() throws Exception {
        createTask();
        mvc.perform(get("/api/projects/p").session(session("student-2"))).andExpect(status().isOk()).andExpect(jsonPath("$.id").value("p")).andExpect(jsonPath("$.stages.length()").value(1)).andExpect(jsonPath("$.stages[0].tasks.length()").value(1)).andExpect(jsonPath("$.stages[0].tasks[0].weeks[0]").value(4)).andExpect(jsonPath("$.stages[0].tasks[0].assignees.length()").value(2));
    }
    @Test
    void invalidWeeks() throws Exception {
        String[] invalidValues = {
                "[4.5]",
                "[\"4\"]",
                "[4,4]",
                "[0]",
                "[54]",
                "[]"
        };
        for (String value : invalidValues) {
            mvc.perform(post(CREATE).session(session("student-1")).contentType("application/json").content(BODY.replace("[5,4]", value))).andExpect(status().isBadRequest());
        }
        assertEquals(0, jdbc.queryForObject(
                        "SELECT COUNT(*) FROM tasks",
                        Integer.class
                )
        );
    }
    @Test
    void invalidProgress() throws Exception {
        String path = createTask();
        String url = path + "/assignees/student-1";
        String[] values = {
                "101",
                "-1",
                "12.5",
                "true",
                "\"65\"",
                "null"
        };
        for (String value : values) {
            mvc.perform(patch(url).session(session("student-1")).contentType("application/json").content("{\"progress\":" + value + "}")).andExpect(status().isBadRequest());
        }
    }
    @Test
    void updateTaskAndKeepProgress() throws Exception {
        String path = createTask();
        MockHttpSession user = session("student-1");
        mvc.perform(patch(path + "/assignees/student-1").session(user).contentType("application/json").content("""
                            {"progress":65}
                                """)).andExpect(status().isNoContent());
        String newBody = BODY.replace("student-2", "student-3").replace("负责访谈", "负责访谈及总结");
        mvc.perform(put(path).session(user).contentType("application/json").content(newBody)).andExpect(status().isNoContent());
        List<Integer> results = jdbc.queryForList(
                """
                SELECT progress
                FROM task_assignees
                ORDER BY person_id
                """,
                Integer.class
        );
        assertEquals(List.of(65, 0), results);
        mvc.perform(get("/api/projects/p").session(session("student-2"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/projects/p").session(session("student-3"))).andExpect(status().isOk());
    }
    @Test
    void duplicateAssignee() throws Exception {
        String path = createTask();
        String invalidBody = BODY.replace(
                "student-2",
                "student-1"
        );
        mvc.perform(put(path).session(session("student-1")).contentType("application/json").content(invalidBody)).andExpect(status().isBadRequest());
        assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM task_assignees", Integer.class));
    }
    @Test
    void deleteTask() throws Exception {
        String path = createTask();
        mvc.perform(delete(path).session(session("student-1"))).andExpect(status().isNoContent());
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM tasks", Integer.class));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM task_assignees", Integer.class));
        mvc.perform(delete(path).session(session("student-1"))).andExpect(status().isNotFound());
    }
    @Test
    void permissionCheck() throws Exception {
        mvc.perform(post(CREATE).contentType("application/json").content(BODY)).andExpect(status().isUnauthorized());
        mvc.perform(post(CREATE).session(session("student-2")).contentType("application/json").content(BODY)).andExpect(status().isForbidden());
        String path = createTask();
        mvc.perform(patch(path + "/assignees/student-2").session(session("student-2")).contentType("application/json").content("""
                                {"progress":50}
                                """)).andExpect(status().isForbidden());
    }
    @Test
    void closedStage() throws Exception {
        String path = createTask();
        jdbc.update(
                "UPDATE stages SET status='closed' WHERE id='s'"
        );
        MockHttpSession user = session("student-1");
        mvc.perform(post(CREATE).session(user).contentType("application/json").content(BODY)).andExpect(status().isConflict());
        mvc.perform(put(path).session(user).contentType("application/json").content(BODY)).andExpect(status().isConflict());
        mvc.perform(delete(path).session(user)).andExpect(status().isConflict());
        mvc.perform(patch(path + "/assignees/student-1").session(user).contentType("application/json").content("""
                                {"progress":80}
                                """)).andExpect(status().isConflict());
        mvc.perform(get("/api/projects/p").session(user)).andExpect(status().isOk());
    }
    @Test
    void closedProject() throws Exception {
        String path = createTask();
        jdbc.update(
                "UPDATE projects SET status='closed' WHERE id='p'"
        );
        mvc.perform(put(path).session(session("student-1")).contentType("application/json").content(BODY))
                .andExpect(status().isConflict());
        mvc.perform(delete(path).session(session("student-1"))).andExpect(status().isConflict());
    }
}