package ru.campus;

import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import java.util.*;

@Path("/")
@Produces("application/json")
public class CampusResource {
    @EJB private CampusBean service;

    @GET @Path("info")
    public Map<String,Object> info() { return Map.of("platform","Jakarta EE","events",false); }

    @GET @Path("groups")
    public List<StudyGroup> groups() { return service.groups(); }

    @GET @Path("students")
    public List<Student> students() { return service.students(); }

    @GET @Path("groups/{id}")
    public StudyGroup group(@PathParam("id") long id) { return service.group(id); }

    @GET @Path("students/{id}")
    public Student student(@PathParam("id") long id) { return service.student(id); }

    @POST @Path("groups") @Consumes("application/json")
    public Response create(StudyGroup group) {
        return Response.status(201).entity(service.saveGroup(null,group)).build();
    }

    @POST @Path("students") @Consumes("application/json")
    public Response create(Student student) {
        return Response.status(201).entity(service.saveStudent(null,student)).build();
    }

    @PUT @Path("groups/{id}") @Consumes("application/json")
    public StudyGroup update(@PathParam("id") long id, StudyGroup group) {
        return service.saveGroup(id,group);
    }

    @PUT @Path("students/{id}") @Consumes("application/json")
    public Student update(@PathParam("id") long id, Student student) {
        return service.saveStudent(id,student);
    }

    @DELETE @Path("groups/{id}")
    public void deleteGroup(@PathParam("id") long id) { service.removeGroup(id); }

    @DELETE @Path("students/{id}")
    public void deleteStudent(@PathParam("id") long id) { service.removeStudent(id); }
}
