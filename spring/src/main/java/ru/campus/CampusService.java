package ru.campus;

import jakarta.persistence.*;
import java.time.Instant;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CampusService extends Catalog {
    @PersistenceContext private EntityManager em;
    private final JdbcTemplate sql;
    private final ObjectMapper mapper;

    public CampusService(JdbcTemplate sql, ObjectMapper mapper) {
        this.sql = sql;
        this.mapper = mapper;
    }

    @Override public StudyGroup saveGroup(Long id, StudyGroup group) { return super.saveGroup(id,group); }
    @Override public Student saveStudent(Long id, Student student) { return super.saveStudent(id,student); }
    @Override public void removeGroup(Long id) { super.removeGroup(id); }
    @Override public void removeStudent(Long id) { super.removeStudent(id); }

    @Override protected EntityManager db() { return em; }

    @Override protected void changed(String action, String type, Long id, Object snapshot) {
        Change event = new Change(Instant.now().toString(), action, type, id, mapper.valueToTree(snapshot));
        try {
            sql.update("insert into outbox(payload) values (?)", mapper.writeValueAsString(event));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
