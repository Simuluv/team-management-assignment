package org.example.hw2;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.schema-locations=file:db/01_users.sql",
        "spring.sql.init.data-locations=file:db/04_seed_users.sql"
})
@AutoConfigureMockMvc
class AuthTests {
    @Autowired
    private MockMvc mvc;

    private MockHttpSession login() throws Exception {
        var result = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("""
                                {"username":" student1 ","password":"CourseStudent1!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("student-1"))
                .andExpect(jsonPath("$.name").value("王小明"))
                .andExpect(jsonPath("$.role").value("student"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void loginAndLogout() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        MockHttpSession session = login();
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("student-1"));
        mvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andExpect(cookie().maxAge("JSESSIONID", 0));
        assertTrue(session.isInvalid());
        mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
    }

    @Test
    void invalidLogin() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("""
                                {"username":"admin","password":"CourseAdmin1! "}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("""
                                {"username":"admin","password":123}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void peopleByRole() throws Exception {
        mvc.perform(get("/api/people")).andExpect(status().isUnauthorized());
        MockHttpSession session = login();
        mvc.perform(get("/api/people?role=teacher").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("张老师"))
                .andExpect(jsonPath("$[0].length()").value(2));
        mvc.perform(get("/api/people?role=student").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/people?role=admin").session(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/people").session(session)).andExpect(status().isBadRequest());
    }
}
