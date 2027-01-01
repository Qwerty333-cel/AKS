package ru.campus;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1","campus.mail.to="})
@AutoConfigureMockMvc
class CampusTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    @Test void invalidStudentUpdateRollsBack() throws Exception {
        var before = mvc.perform(get("/api/students/1").accept("application/json"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        var student = (com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(before);
        student.put("name", "Тестовый Студент").put("age", 7);
        mvc.perform(put("/api/students/1").contentType("application/json")
            .content(json.writeValueAsBytes(student))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/students/1").accept("application/json"))
            .andExpect(content().bytes(before));
        assertEquals(0, db.queryForObject(
            "select count(*) from audit_log where kind='student' and entity_id=1", Integer.class));
    }

    @Test void groupLifecycle() throws Exception {
        mvc.perform(delete("/api/groups/1")).andExpect(status().isConflict());
        mvc.perform(get("/api/groups/1")).andExpect(status().isOk());
        String group = """
            <StudyGroup><code>ТЕСТ-11</code><program>Информатика</program>
            <course>1</course><curator>Пётр Иванов</curator></StudyGroup>""";
        var result = mvc.perform(post("/api/groups").contentType("application/xml").content(group)
                .accept("application/json")).andExpect(status().isCreated()).andReturn();
        long id = json.readTree(result.getResponse().getContentAsByteArray()).get("id").asLong();
        mvc.perform(post("/api/groups").contentType("application/xml").content(group)).andExpect(status().isConflict());
        mvc.perform(get("/api/groups/"+id).accept("application/xml"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("<?xml-stylesheet")));
        mvc.perform(delete("/api/groups/"+id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/groups/"+id)).andExpect(status().isNotFound());
        await().atMost(Duration.ofSeconds(15)).untilAsserted(()->{
            assertEquals(2,db.queryForObject("select count(*) from audit_log where entity_id=?",Integer.class,id));
            assertEquals("DEMO",db.queryForObject("select max(status) from notices",String.class));
            assertEquals(0,db.queryForObject("select count(*) from outbox",Integer.class));
        });
    }
}
