package ru.campus;

import jakarta.persistence.*;

@Entity
@Table(name = "study_groups")
public class StudyGroup {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "campus_ids")
    private Long id;
    private String code;
    private String program;
    private Integer course;
    private String curator;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getProgram() { return program; }
    public void setProgram(String program) { this.program = program; }

    public Integer getCourse() { return course; }
    public void setCourse(Integer course) { this.course = course; }

    public String getCurator() { return curator; }
    public void setCurator(String curator) { this.curator = curator; }
}
