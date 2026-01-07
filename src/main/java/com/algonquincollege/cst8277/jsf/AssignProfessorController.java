/********************************************************************************************************
 * File:  AssignProfessorController.java
 * Course Materials CST 8277
 * 
 * Controller for assigning professors to students via REST API
 * 
 */
package com.algonquincollege.cst8277.jsf;

import java.io.Serializable;
import java.net.URI;
import java.util.List;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.logging.LoggingFeature;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.ServletContext;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

import com.algonquincollege.cst8277.utility.MyConstants;
import com.algonquincollege.cst8277.entity.Student;
import com.algonquincollege.cst8277.entity.Course;
import com.algonquincollege.cst8277.entity.Professor;
import com.algonquincollege.cst8277.entity.CourseRegistration;
import com.algonquincollege.cst8277.rest.resource.MyObjectMapperProvider;

@Named("assignProfessorController")
@SessionScoped
public class AssignProfessorController implements Serializable, MyConstants {
    private static final long serialVersionUID = 1L;

    @Inject
    protected FacesContext facesContext;
    @Inject
    protected ExternalContext externalContext;
    @Inject
    protected ServletContext sc;
    @Inject
    protected LoginBean loginBean;

    protected List<Student> listOfStudents;
    protected List<Course> listOfCourses;
    protected List<Professor> listOfProfessors;

    protected Integer selectedStudentId;
    protected Integer selectedCourseId;
    protected Integer selectedProfessorId;

    static URI uri;
    static HttpAuthenticationFeature auth;
    protected Client client;
    protected WebTarget webTarget;

    @PostConstruct
    public void initialize() {
        uri = UriBuilder
                .fromUri(APPLICATION_CONTEXT_ROOT + APPLICATION_API_VERSION)
                .scheme(HTTP_SCHEMA)
                .host(HOST)
                .port(PORT)
                .build();

        auth = HttpAuthenticationFeature.basic(loginBean.getUsername(), loginBean.getPassword());

        client = ClientBuilder.newClient(
                new ClientConfig().register(MyObjectMapperProvider.class).register(new LoggingFeature()));

        webTarget = client.target(uri);

        loadStudents();
        loadCourses();
        loadProfessors();
    }

    public void loadStudents() {
        Response response = webTarget
                .register(auth)
                .path(STUDENT_RESOURCE_NAME)
                .request()
                .get();
        listOfStudents = response.readEntity(new GenericType<List<Student>>() {});
    }

    public void loadCourses() {
        Response response = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME)
                .request()
                .get();
        listOfCourses = response.readEntity(new GenericType<List<Course>>() {});
    }

    public void loadProfessors() {
        Response response = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME)
                .request()
                .get();
        listOfProfessors = response.readEntity(new GenericType<List<Professor>>() {});
    }

    public String assignProfessor() {
        if (selectedStudentId == null || selectedCourseId == null || selectedProfessorId == null) {
            facesContext.addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, "All selections are required!", null));
            return null;
        }

        // 1. Fetch existing registration
        CourseRegistration existing = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME + "/" + selectedStudentId + "/" + selectedCourseId)
                .request()
                .get(CourseRegistration.class);

        if (existing == null) {
            facesContext.addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Registration not found!", null));
            return null;
        }

        // 2. Update only the professor
        existing.setProfessor(new Professor());
        existing.getProfessor().setId(selectedProfessorId);

        // 3. Send the updated full object back to REST
        Response response = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME + "/" + selectedStudentId + "/" + selectedCourseId)
                .request()
                .put(Entity.json(existing));

        if (response.getStatus() == 200) {
            facesContext.addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Professor assigned successfully!", null));
        } else {
            facesContext.addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failed to assign professor.", null));
        }

        return null; // stay on same page
    }

    // -------------------------
    // Getters & Setters
    // -------------------------
    public List<Student> getListOfStudents() { return listOfStudents; }
    public List<Course> getListOfCourses() { return listOfCourses; }
    public List<Professor> getListOfProfessors() { return listOfProfessors; }

    public Integer getSelectedStudentId() { return selectedStudentId; }
    public void setSelectedStudentId(Integer selectedStudentId) { this.selectedStudentId = selectedStudentId; }

    public Integer getSelectedCourseId() { return selectedCourseId; }
    public void setSelectedCourseId(Integer selectedCourseId) { this.selectedCourseId = selectedCourseId; }

    public Integer getSelectedProfessorId() { return selectedProfessorId; }
    public void setSelectedProfessorId(Integer selectedProfessorId) { this.selectedProfessorId = selectedProfessorId; }
}
