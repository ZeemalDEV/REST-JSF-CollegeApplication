package com.algonquincollege.cst8277.jsf;

import java.io.Serializable;
import java.net.URI;
import java.util.Iterator;
import java.util.List;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.logging.LoggingFeature;

import com.algonquincollege.cst8277.entity.Course;
import com.algonquincollege.cst8277.rest.resource.MyObjectMapperProvider;
import com.algonquincollege.cst8277.utility.MyConstants;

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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

@Named("courseController")
@SessionScoped
public class CourseController implements Serializable, MyConstants {

    private static final long serialVersionUID = 1L;

    @Inject
    protected FacesContext facesContext;

    @Inject
    protected ExternalContext externalContext;

    @Inject
    protected ServletContext sc;

    @Inject
    protected LoginBean loginBean;

    protected List<Course> courses;
    protected boolean adding;

    static URI uri;
    static HttpAuthenticationFeature auth;
    protected Client client;
    protected WebTarget webTarget;

    public CourseController() {
        super();
    }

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
                new ClientConfig()
                        .register(MyObjectMapperProvider.class)
                        .register(new LoggingFeature())
        );

        webTarget = client.target(uri);

        loadCourses();
    }
    
    protected Course newCourse = new Course();

    public Course getNewCourse() {
        return newCourse;
    }

    public void setNewCourse(Course newCourse) {
        this.newCourse = newCourse;
    }


    // -----------------------------------------------
    // LOAD LIST
    // -----------------------------------------------
    public void loadCourses() {
        Response response = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .get();

        courses = response.readEntity(new GenericType<List<Course>>() {});
    }

    public List<Course> getCourses() {
        return courses;
    }

    // -----------------------------------------------
    // ADDING STATE
    // -----------------------------------------------
    public boolean isAdding() {
        return adding;
    }

    public void setAdding(boolean adding) {
        this.adding = adding;
    }

    public void toggleAdding() {
        this.adding = !this.adding;
    }

    // -----------------------------------------------
    // EDIT MODE
    // -----------------------------------------------
    public String editCourse(Course c) {
        c.setEditable(true);
        return null;
    }

    public String cancelUpdate(Course c) {
        c.setEditable(false);
        return null;
    }

    // -----------------------------------------------
    // UPDATE COURSE (PUT)
    // -----------------------------------------------
    public String updateCourse(Course c) {
        Response response = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME + "/" + c.getId())
                .request(MediaType.APPLICATION_JSON)
                .put(Entity.json(c));

        Course updated = response.readEntity(Course.class);
        updated.setEditable(false);

        int idx = courses.indexOf(c);
        courses.set(idx, updated);

        return null;
    }

    // -----------------------------------------------
    // DELETE COURSE (DELETE)
    // -----------------------------------------------
    public String deleteCourse(int courseId) {

        // First GET to see if exists
        Response getResponse = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME + "/" + courseId)
                .request(MediaType.APPLICATION_JSON)
                .get();

        if (getResponse.getStatus() != 200) {
            return null;
        }

        Course existing = getResponse.readEntity(Course.class);

        Response delResponse = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME + "/" + existing.getId())
                .request(MediaType.APPLICATION_JSON)
                .delete();

        courses.remove(existing);

        return null;
    }

    // -----------------------------------------------
    // CREATE NEW COURSE (POST)
    // -----------------------------------------------
    public String addNewCourse(Course newCourse) {

        Response response = webTarget
                .register(auth)
                .path(COURSE_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .post(Entity.json(newCourse));

        Course created = response.readEntity(Course.class);
        courses.add(created);
        
        this.newCourse = new Course();  // reset
        this.adding = false;

        return null;

    }

    // -----------------------------------------------
    // REFRESH PAGE
    // -----------------------------------------------
    public String refreshCourseForm() {

        Iterator<FacesMessage> it = facesContext.getMessages();
        while (it.hasNext()) {
            it.remove();
        }

        loadCourses();
        return MAIN_PAGE_REDIRECT;
        }
}