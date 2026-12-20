package org.example.hw2;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:projects;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.schema-locations=file:db/01_users.sql,classpath:projects-h2.sql,file:db/03_tasks_assignees.sql",
        "spring.sql.init.data-locations=file:db/04_seed_users.sql"
})
@AutoConfigureMockMvc
@Sql(statements = {"DELETE FROM tasks", "DELETE FROM stages", "DELETE FROM projects"},
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ProjectListTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PermissionService permissionService;

    private MockHttpSession session(String id) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", id);
        return session;
    }

    private void createProject() {
        jdbc.update("INSERT INTO projects (id, name, description, leader_id) VALUES ('p1', '项目一', '简介', 'teacher-1')");
    }

    @Test
    void listRequiresLogin() throws Exception {
        mvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/projects").session(session("admin-1")))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void adminAndOtherTeacherCanViewProject() throws Exception {
        createProject();
        for (String id : new String[]{"admin-1", "teacher-2"}) {
            mvc.perform(get("/api/projects").session(session(id)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value("p1"))
                    .andExpect(jsonPath("$[0].name").value("项目一"))
                    .andExpect(jsonPath("$[0].description").value("简介"))
                    .andExpect(jsonPath("$[0].status").value("open"))
                    .andExpect(jsonPath("$[0].leader.id").value("teacher-1"))
                    .andExpect(jsonPath("$[0].leader.name").value("张老师"));
        }
        CurrentUser teacher = new CurrentUser("teacher-2", "李老师", "teacher");
        assertTrue(permissionService.canViewProject(teacher, "p1"));
        assertFalse(permissionService.canViewProject(teacher, "missing"));
    }

    @Test
    void studentVisibilityFollowsCurrentAssignments() throws Exception {
        createProject();
        CurrentUser student = new CurrentUser("student-1", "王小明", "student");
        MockHttpSession session = session(student.id());
        jdbc.update("""
                INSERT INTO stages (id, name, description, project_id, created_by, student_leader_id)
                VALUES ('s1', '阶段一', '', 'p1', 'teacher-1', 'student-1')
                """);
        assertTrue(permissionService.canViewProject(student, "p1"));
        jdbc.update("INSERT INTO tasks (id, stage_id, name, description, weeks) VALUES ('t1', 's1', '任务一', '', '[1]')");
        jdbc.update("INSERT INTO task_assignees (task_id, person_id, goal) VALUES ('t1', 'student-1', '')");
        mvc.perform(get("/api/projects").session(session))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("p1"));

        jdbc.update("UPDATE stages SET student_leader_id = NULL, status = 'closed' WHERE id = 's1'");
        jdbc.update("UPDATE projects SET status = 'closed' WHERE id = 'p1'");
        assertTrue(permissionService.canViewProject(student, "p1"));
        mvc.perform(get("/api/projects").session(session))
                .andExpect(jsonPath("$[0].status").value("closed"));

        jdbc.update("DELETE FROM tasks WHERE id = 't1'");
        assertFalse(permissionService.canViewProject(student, "p1"));
        mvc.perform(get("/api/projects").session(session))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }
}
