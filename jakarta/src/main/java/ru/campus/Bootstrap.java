package ru.campus;

import jakarta.annotation.*;
import jakarta.ejb.*;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;

@Startup
@Singleton
public class Bootstrap {
    @Resource(lookup="java:comp/DefaultDataSource")
    private DataSource source;

    @PostConstruct
    public void init() {
        try (var conn = source.getConnection(); var stmt = conn.createStatement()) {
            for (String file : new String[]{"/db/schema.sql", "/db/data.sql"}) {
                try (var input = getClass().getResourceAsStream(file)) {
                    String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    for (String command : sql.split(";")) if (!command.isBlank()) stmt.execute(command);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Ошибка инициализации базы",e);
        }
    }
}
