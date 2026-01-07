/********************************************************************************************************
 * File:  AssignGradeController.java
 * Course Materials CST 8277
 * 
 * Controller for assigning grades to students via REST API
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
import com.algonquincollege.cst8277.entity.CourseRegistration;

@Named("assignGradeController")
@SessionScoped
public class AssignGradeController implements Serializable, MyConstants {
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

    protected Integer selectedStudentId;
    protected Integer selectedCourseId;
    protected String selectedGrade;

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

        client = ClientBuilder.newClient(new ClientConfig().register(new LoggingFeature()));

        webTarget = client.target(uri);

        loadStudents();
        loadCourses();
    }

    public void loadStudents() {
        Response response = webTarget
                .register(auth)
                .path(STUDENT_RESOURCE_NAME)
                .request()
                .get();
        if (response.getStatus() == 200) {
            listOfStudents = response.readEntity(new GenericType<List<Student>>() {});
        } else {
            facesContext.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Failed to load students from REST API.", null));
        }
    }

    public void loadCourses() {
        Response response = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME)
                .request()
                .get();
        if (response.getStatus() == 200) {
            listOfCourses = response.readEntity(new GenericType<List<Course>>() {});
        } else {
            facesContext.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Failed to load courses from REST API.", null));
        }
    }

    public String assignGrade() {
        if (selectedStudentId == null || selectedCourseId == null || selectedGrade == null || selectedGrade.isBlank()) {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "All selections are required!", null));
            return null;
        }

        // --------------------------
        // 1. Fetch existing registration safely
        // --------------------------
        Response getResponse = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME + "/" + selectedStudentId + "/" + selectedCourseId)
                .request()
                .get();

        if (getResponse.getStatus() == 404) {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Course registration not found!", null));
            return null;
        } else if (getResponse.getStatus() != 200) {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Failed to retrieve registration. Status: " + getResponse.getStatus(), null));
            return null;
        }

        CourseRegistration existing = getResponse.readEntity(CourseRegistration.class);

        // --------------------------
        // 2. Update grade
        // --------------------------
        existing.setLetterGrade(selectedGrade);

        // --------------------------
        // 3. PUT updated registration
        // --------------------------
        Response updateResponse = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME + "/" + selectedStudentId + "/" + selectedCourseId)
                .request()
                .put(Entity.json(existing));

        if (updateResponse.getStatus() == 200) {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Grade assigned successfully!", null));
        } else {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Failed to assign grade. Status: " + updateResponse.getStatus(), null));
        }

        return null; // stay on same page
    }

    // -------------------------
    // Getters & Setters
    // -------------------------
    public List<Student> getListOfStudents() { return listOfStudents; }
    public List<Course> getListOfCourses() { return listOfCourses; }

    public Integer getSelectedStudentId() { return selectedStudentId; }
    public void setSelectedStudentId(Integer selectedStudentId) { this.selectedStudentId = selectedStudentId; }

    public Integer getSelectedCourseId() { return selectedCourseId; }
    public void setSelectedCourseId(Integer selectedCourseId) { this.selectedCourseId = selectedCourseId; }

    public String getSelectedGrade() { return selectedGrade; }
    public void setSelectedGrade(String selectedGrade) { this.selectedGrade = selectedGrade; }
}
