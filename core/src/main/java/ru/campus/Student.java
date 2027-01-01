package ru.campus;

import jakarta.persistence.*;

@Entity
@SequenceGenerator(name = "campus_ids", sequenceName = "campus_seq", allocationSize = 1, initialValue = 1000)
@Table(name = "students")
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "campus_ids")
    private Long id;
    private String name;
    private String email;
    @Column(name = "group_id")
    private Long groupId;
    private Integer age;
    private String funding;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public String getFunding() { return funding; }
    public void setFunding(String funding) { this.funding = funding; }
}
