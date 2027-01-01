package ru.campus;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;

record Change(String occurred, String action, String kind, long entityId, JsonNode details) {
    boolean valid() {
        if (occurred == null || action == null || kind == null || details == null) return false;
        try {
            Instant.parse(occurred);
        } catch (DateTimeParseException e) {
            return false;
        }
        JsonNode id = details.path("id");
        JsonNode label = details.path(labelField());
        return Set.of("CREATE", "UPDATE", "DELETE").contains(action)
            && Set.of("group", "student").contains(kind)
            && entityId > 0 && details.isObject()
            && id.isIntegralNumber() && id.canConvertToLong() && id.longValue() == entityId
            && label.isTextual() && !label.textValue().isBlank();
    }

    String labelField() { return "student".equals(kind) ? "name" : "code"; }
}
