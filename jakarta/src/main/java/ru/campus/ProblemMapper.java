package ru.campus;

import jakarta.ws.rs.ext.*;
import jakarta.ws.rs.core.Response;
import java.util.Map;

@Provider
public class ProblemMapper implements ExceptionMapper<Problem> {
    public Response toResponse(Problem p) {
        return Response.status(p.status).entity(Map.of("message",p.getMessage())).type("application/json").build();
    }
}
