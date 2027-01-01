package ru.campus;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;

/** Общие правила двух приложений. Транзакцию открывает Spring или EJB. */
public abstract class Catalog {
    protected abstract EntityManager db();
    protected abstract void changed(String action, String type, Long id, Object snapshot);

    public List<StudyGroup> groups() {
        return db().createQuery("select g from StudyGroup g order by g.code", StudyGroup.class).getResultList();
    }

    public List<Student> students() {
        return db().createQuery("select s from Student s order by s.name", Student.class).getResultList();
    }

    public StudyGroup group(Long id) {
        StudyGroup group = db().find(StudyGroup.class, id);
        if (group == null) throw new Problem(404, "Группа не найдена");
        return group;
    }

    public Student student(Long id) {
        Student student = db().find(Student.class, id);
        if (student == null) throw new Problem(404, "Студент не найден");
        return student;
    }

    private String text(String value, int max, String label) {
        if (value == null || value.isBlank() || value.strip().length() > max ||
                value.chars().anyMatch(Character::isISOControl))
            throw new Problem(400, "Поле «" + label + "» должно содержать от 1 до " + max + " символов");
        return value.strip();
    }

    private int range(Integer n, int min, int max, String label) {
        if (n == null || n < min || n > max)
            throw new Problem(400, label + " должен быть от " + min + " до " + max);
        return n;
    }

    public StudyGroup saveGroup(Long id, StudyGroup input) {
        if (input == null) throw new Problem(400, "Укажите данные группы");
        String code = text(input.getCode(),24,"Группа").toUpperCase(Locale.ROOT);
        if (!code.matches("[А-ЯЁA-Z0-9][А-ЯЁA-Z0-9._-]{0,23}"))
            throw new Problem(400, "В шифре допустимы буквы, цифры, дефис, точка и подчёркивание");
        if (groups().stream().anyMatch(g -> g.getCode().equals(code) && !g.getId().equals(id)))
            throw new Problem(409, "Группа с таким шифром уже существует");
        StudyGroup g = id == null ? new StudyGroup() : group(id);
        g.setCode(code);
        g.setProgram(text(input.getProgram(),120,"Направление"));
        g.setCourse(range(input.getCourse(),1,6,"Курс"));
        g.setCurator(text(input.getCurator(),100,"Куратор"));
        if (id == null) db().persist(g);
        db().flush();
        changed(id == null ? "CREATE" : "UPDATE", "group", g.getId(), g);
        return g;
    }

    public Student saveStudent(Long id, Student input) {
        if (input == null) throw new Problem(400, "Укажите данные студента");
        String email = text(input.getEmail(),160,"Почта").toLowerCase(Locale.ROOT);
        if (!email.matches("[^ @]+@[^ @.]+([.][^ @.]+)+")) throw new Problem(400,"Проверьте адрес почты");
        if (students().stream().anyMatch(s -> s.getEmail().equals(email) && !s.getId().equals(id)))
            throw new Problem(409, "Такая почта уже указана у другого студента");
        if (input.getGroupId() == null || db().find(StudyGroup.class,input.getGroupId()) == null)
            throw new Problem(400, "Выберите существующую группу");
        if (!"BUDGET".equals(input.getFunding()) && !"CONTRACT".equals(input.getFunding()))
            throw new Problem(400, "Укажите основу обучения BUDGET или CONTRACT");
        Student s = id == null ? new Student() : student(id);
        s.setName(text(input.getName(),100,"Фамилия и имя"));
        s.setEmail(email);
        s.setGroupId(input.getGroupId());
        s.setAge(range(input.getAge(),14,100,"Возраст"));
        s.setFunding(input.getFunding());
        if (id == null) db().persist(s);
        db().flush();
        changed(id == null ? "CREATE" : "UPDATE", "student", s.getId(), s);
        return s;
    }

    public void removeGroup(Long id) {
        StudyGroup g = group(id);
        if (students().stream().anyMatch(s -> s.getGroupId().equals(id)))
            throw new Problem(409, "Сначала переведите студентов в другую группу");
        changed("DELETE", "group", id, g);
        db().remove(g);
    }

    public void removeStudent(Long id) {
        Student s = student(id);
        changed("DELETE", "student", id, s);
        db().remove(s);
    }
}
