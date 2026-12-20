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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:project_stage;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.schema-locations=file:db/01_users.sql,classpath:projects-h2.sql,file:db/03_tasks_assignees.sql",
        "spring.sql.init.data-locations=file:db/04_seed_users.sql"
})
@AutoConfigureMockMvc
@Sql(statements = {"DELETE FROM tasks", "DELETE FROM stages", "DELETE FROM projects"},
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ProjectStageTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private static final String ADMIN = "admin-1";
    private static final String T1 = "teacher-1";
    private static final String T2 = "teacher-2";
    private static final String STUDENT = "student-1";

    private static final String PROJECTS = "/api/projects";
    private static final String PROJECT = PROJECTS + "/p";
    private static final String STAGES = PROJECT + "/stages";
    private static final String STAGE = "/api/stages/s";

    private static final String PROJECT_BODY = """
            {"name":" 校园项目 ","description":"项目说明","leaderId":"teacher-1"}
            """;
    private static final String STAGE_BODY = """
            {"name":" 需求分析 ","description":"阶段说明","studentLeaderId":"student-2"}
            """;

    // 每个测试独立起步。teacher-1 负责项目并创建阶段，student-1 是阶段负责人。
    @BeforeEach
    void prepareData() {
        jdbc.update("""
                INSERT INTO projects (id, name, description, leader_id)
                VALUES ('p', '原项目', '', 'teacher-1')
                """);
        jdbc.update("""
                INSERT INTO stages (id, name, description, project_id, created_by, student_leader_id)
                VALUES ('s', '原阶段', '', 'p', 'teacher-1', 'student-1')
                """);
    }

    private MockHttpSession session(String userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", userId);
        return session;
    }

    private ResultActions send(MockHttpServletRequestBuilder request,
                               String userId, String body) throws Exception {
        return mvc.perform(request.session(session(userId))
                .contentType("application/json").content(body));
    }

    private ResultActions close(String path, String userId) throws Exception {
        return mvc.perform(post(path + "/close").session(session(userId)));
    }

    private String read(String sql) {
        return jdbc.queryForObject(sql, String.class);
    }

    // 06 创建项目
    @Test
    void createProjectSuccess() throws Exception {
        send(post(PROJECTS), ADMIN, PROJECT_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("校园项目"))
                .andExpect(jsonPath("$.leader.id").value(T1))
                .andExpect(jsonPath("$.status").value("open"));
        assertEquals("校园项目", read("SELECT name FROM projects WHERE id <> 'p'"));
    }

    @Test
    void createProjectPermission() throws Exception {
        mvc.perform(post(PROJECTS).contentType("application/json").content(PROJECT_BODY))
                .andExpect(status().isUnauthorized());
        send(post(PROJECTS), STUDENT, PROJECT_BODY).andExpect(status().isForbidden());
        send(post(PROJECTS), T2, PROJECT_BODY).andExpect(status().isForbidden());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM projects", Integer.class));
    }

    @Test
    void invalidProjectParams() throws Exception {
        for (String body : List.of(
                PROJECT_BODY.replace("校园项目", " "),
                PROJECT_BODY.replace("校园项目", "项".repeat(41)),
                PROJECT_BODY.replace("项目说明", "字".repeat(501)),
                PROJECT_BODY.replace(T1, STUDENT),
                PROJECT_BODY.replace(T1, "missing"),
                PROJECT_BODY.replace("leaderId", "other"))) {
            send(post(PROJECTS), ADMIN, body).andExpect(status().isBadRequest());
            send(put(PROJECT), ADMIN, body).andExpect(status().isBadRequest());
        }
        assertEquals("原项目", read("SELECT name FROM projects"));
    }

    // 08 编辑项目
    @Test
    void updateProjectSuccess() throws Exception {
        send(put(PROJECT), T1, PROJECT_BODY)
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        assertEquals("校园项目", read("SELECT name FROM projects WHERE id='p'"));
        assertEquals("项目说明", read("SELECT description FROM projects WHERE id='p'"));
        assertEquals("p", read("SELECT project_id FROM stages WHERE id='s'"));
    }

    @Test
    void updateProjectPermission() throws Exception {
        send(put(PROJECT), T2, PROJECT_BODY.replace(T1, T2)).andExpect(status().isForbidden());
        send(put(PROJECT), STUDENT, PROJECT_BODY).andExpect(status().isForbidden());
        send(put(PROJECT), T1, PROJECT_BODY.replace(T1, T2)).andExpect(status().isForbidden());
        assertEquals(T1, read("SELECT leader_id FROM projects"));
        assertEquals("原项目", read("SELECT name FROM projects"));
    }

    @Test
    void changeProjectLeader() throws Exception {
        String transferred = PROJECT_BODY.replace(T1, T2);
        send(put(PROJECT), ADMIN, transferred).andExpect(status().isNoContent());
        assertEquals(T2, read("SELECT leader_id FROM projects"));
        assertEquals(T1, read("SELECT created_by FROM stages"));
        send(put(PROJECT), T1, PROJECT_BODY).andExpect(status().isForbidden());
        send(put(STAGE), T1, STAGE_BODY).andExpect(status().isForbidden());
        send(put(STAGE), T2, STAGE_BODY).andExpect(status().isNoContent());
    }

    // 10 创建阶段
    @Test
    void createStageSuccess() throws Exception {
        send(post(STAGES), T2, STAGE_BODY).andExpect(status().isForbidden());
        send(post(STAGES), T1, STAGE_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("需求分析"))
                .andExpect(jsonPath("$.createdBy.id").value(T1))
                .andExpect(jsonPath("$.studentLeader.id").value("student-2"))
                .andExpect(jsonPath("$.status").value("open"))
                .andExpect(jsonPath("$.tasks.length()").value(0));
        assertEquals("p", read("SELECT project_id FROM stages WHERE id <> 's'"));
    }

    @Test
    void invalidStageParams() throws Exception {
        for (String body : List.of(
                STAGE_BODY.replace("需求分析", " "),
                STAGE_BODY.replace("需求分析", "阶".repeat(31)),
                STAGE_BODY.replace("阶段说明", "字".repeat(301)),
                STAGE_BODY.replace("student-2", T1),
                STAGE_BODY.replace("student-2", "missing"),
                STAGE_BODY.replace("studentLeaderId", "other"),
                """
                {"name":"测试","description":"","leaderProvided":true}
                """)) {
            send(post(STAGES), T1, body).andExpect(status().isBadRequest());
            send(put(STAGE), T1, body).andExpect(status().isBadRequest());
        }
        assertEquals(STUDENT, read("SELECT student_leader_id FROM stages"));
        assertEquals("原阶段", read("SELECT name FROM stages"));
    }

    // 11 编辑阶段
    @Test
    void updateStageSuccess() throws Exception {
        send(put(STAGE), STUDENT, STAGE_BODY).andExpect(status().isForbidden());
        send(put(STAGE), ADMIN, STAGE_BODY).andExpect(status().isNoContent());
        assertEquals("需求分析", read("SELECT name FROM stages WHERE id='s'"));
        assertEquals("阶段说明", read("SELECT description FROM stages WHERE id='s'"));
        assertEquals("student-2", read("SELECT student_leader_id FROM stages"));
        assertEquals(T1, read("SELECT created_by FROM stages"));
        assertEquals("p", read("SELECT project_id FROM stages"));
        // 改派后通过项目详情接口核对新旧负责人的可见性。
        mvc.perform(get(PROJECT).session(session(STUDENT))).andExpect(status().isForbidden());
        mvc.perform(get(PROJECT).session(session("student-2"))).andExpect(status().isOk());
    }

    @Test
    void clearStudentLeader() throws Exception {
        String body = """
                {"name":"需求分析","description":"","studentLeaderId":null}
                """;
        send(put(STAGE), T1, body).andExpect(status().isNoContent());
        assertNull(read("SELECT student_leader_id FROM stages WHERE id='s'"));
        mvc.perform(get(PROJECT).session(session(STUDENT))).andExpect(status().isForbidden());
    }

    // 12 关闭阶段
    @Test
    void closeStagePermission() throws Exception {
        close(STAGE, STUDENT).andExpect(status().isForbidden());
        send(put(PROJECT), ADMIN, PROJECT_BODY.replace(T1, T2)).andExpect(status().isNoContent());
        close(STAGE, T1).andExpect(status().isForbidden()); // 创建人已不负责项目
        close(STAGE, T2).andExpect(status().isForbidden()); // 新负责人不是创建人
        assertEquals("open", read("SELECT status FROM stages"));
        close(STAGE, ADMIN).andExpect(status().isNoContent());
    }

    @Test
    void closeStageSuccess() throws Exception {
        close(STAGE, T1).andExpect(status().isNoContent());
        assertEquals("closed", read("SELECT status FROM stages"));
        assertEquals("open", read("SELECT status FROM projects"));
        close(STAGE, T1).andExpect(status().isConflict());
        send(put(STAGE), T1, STAGE_BODY).andExpect(status().isConflict());
        close(STAGE, T2).andExpect(status().isForbidden());
        send(post(STAGES), T1, STAGE_BODY).andExpect(status().isCreated());
    }

    // 09 关闭项目
    @Test
    void closeProjectSuccess() throws Exception {
        close(PROJECT, T2).andExpect(status().isForbidden());
        close(PROJECT, STUDENT).andExpect(status().isForbidden());
        close(PROJECT, T1).andExpect(status().isNoContent());
        assertEquals("closed", read("SELECT status FROM projects"));
        assertEquals("open", read("SELECT status FROM stages"));
        close(PROJECT, T1).andExpect(status().isConflict());
        close(PROJECT, T2).andExpect(status().isForbidden());
    }

    @Test
    void closedProjectReadOnly() throws Exception {
        close(PROJECT, ADMIN).andExpect(status().isNoContent());
        send(put(PROJECT), T1, PROJECT_BODY).andExpect(status().isConflict());
        send(post(STAGES), T1, STAGE_BODY).andExpect(status().isConflict());
        send(put(STAGE), T1, STAGE_BODY).andExpect(status().isConflict());
        close(STAGE, T1).andExpect(status().isConflict());
        mvc.perform(get(PROJECT).session(session(T1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("closed"))
                .andExpect(jsonPath("$.stages[0].status").value("open"));
        assertEquals("原项目", read("SELECT name FROM projects"));
        assertEquals("原阶段", read("SELECT name FROM stages"));
    }

    @Test
    void resourceNotFound() throws Exception {
        String missingProject = "/api/projects/missing";
        String missingStage = "/api/stages/missing";
        send(put(missingProject), T1, PROJECT_BODY).andExpect(status().isNotFound());
        close(missingProject, T1).andExpect(status().isNotFound());
        send(post(missingProject + "/stages"), T1, STAGE_BODY).andExpect(status().isNotFound());
        send(put(missingStage), T1, STAGE_BODY).andExpect(status().isNotFound());
        close(missingStage, T1).andExpect(status().isNotFound());
    }
}
