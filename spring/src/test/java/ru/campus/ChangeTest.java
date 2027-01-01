package ru.campus;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChangeTest {
    private final ObjectMapper json = new ObjectMapper();
    private static final String TIME = "2026-12-20T20:50:27Z";

    @Test void checksEventAndSnapshot() {
        var student = json.createObjectNode().put("id", 7).put("name", "Иванов Никита");
        assertTrue(new Change(TIME, "UPDATE", "student", 7, student).valid());
        assertFalse(new Change(TIME, "UPDATE", "student", 8, student).valid());
        assertFalse(new Change(TIME, "UPDATE", "group", 7, student).valid());
        assertFalse(new Change(TIME, "UNKNOWN", "student", 7, student).valid());
        assertFalse(new Change("bad", "UPDATE", "student", 7, student).valid());
        assertFalse(new Change(null, null, null, 0, null).valid());
    }

    @Test void rejectsInvalidFieldTypesAndEmptyLabels() {
        var group = json.createObjectNode().put("id", 3).put("code", "ПИ-12");
        var event = new Change(TIME, "DELETE", "group", 3, group);
        assertTrue(event.valid());
        group.put("id", "3");
        assertFalse(event.valid());
        group.put("id", 3.9);
        assertFalse(event.valid());
        group.put("id", 3).put("code", " ");
        assertFalse(event.valid());
    }
}
