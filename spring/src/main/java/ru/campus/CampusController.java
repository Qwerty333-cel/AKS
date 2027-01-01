package ru.campus;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api")
public class CampusController {
    private final CampusService service;
    private final JdbcTemplate sql;

    public CampusController(CampusService service, JdbcTemplate sql) {
        this.service = service;
        this.sql = sql;
    }

    @GetMapping("/info")
    public Map<String,Object> info() { return Map.of("platform","Spring Boot", "events",true); }

    @GetMapping("/groups")
    public List<StudyGroup> groups() { return service.groups(); }

    @GetMapping("/groups/{id}")
    public StudyGroup group(@PathVariable Long id) { return service.group(id); }

    @PostMapping("/groups") @ResponseStatus(HttpStatus.CREATED)
    public StudyGroup create(@RequestBody StudyGroup body) { return service.saveGroup(null, body); }

    @PutMapping("/groups/{id}")
    public StudyGroup update(@PathVariable Long id, @RequestBody StudyGroup body) {
        return service.saveGroup(id, body);
    }

    @DeleteMapping("/groups/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable Long id) { service.removeGroup(id); }

    @GetMapping("/students")
    public List<Student> students(@RequestParam(required=false) Long groupId) {
        return service.students().stream().filter(s -> groupId == null || groupId.equals(s.getGroupId())).toList();
    }

    @GetMapping("/students/{id}")
    public Student student(@PathVariable Long id) { return service.student(id); }

    @PostMapping("/students") @ResponseStatus(HttpStatus.CREATED)
    public Student create(@RequestBody Student body) { return service.saveStudent(null, body); }

    @PutMapping("/students/{id}")
    public Student update(@PathVariable Long id, @RequestBody Student body) {
        return service.saveStudent(id, body);
    }

    @DeleteMapping("/students/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@PathVariable Long id) { service.removeStudent(id); }

    record Audit(long id, String occurred, String action, String kind, long entityId, String details) {}
    record Notice(long id, String occurred, String subject, String body, String status) {}

    @GetMapping("/audit")
    public List<Audit> audit() {
        return sql.query("select id,occurred,action,kind,entity_id,details from audit_log order by id desc",
            (r,i) -> new Audit(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getLong(5),r.getString(6)));
    }

    @GetMapping("/notices")
    public List<Notice> notices() {
        return sql.query("select id,occurred,subject,body,status from notices order by id desc",
            (r,i) -> new Notice(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5)));
    }

    @ExceptionHandler(Problem.class)
    public ResponseEntity<Map<String,String>> problem(Problem p) {
        return ResponseEntity.status(p.status).body(Map.of("message",p.getMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String,String>> badInput() {
        return ResponseEntity.badRequest().body(Map.of("message","Проверьте формат запроса и типы полей"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String,String>> conflict() {
        return ResponseEntity.status(409).body(Map.of("message","Данные изменились. Обновите список и проверьте связи"));
    }
}
