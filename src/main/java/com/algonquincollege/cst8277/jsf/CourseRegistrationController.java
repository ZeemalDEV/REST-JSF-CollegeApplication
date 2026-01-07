package com.algonquincollege.cst8277.jsf;

import java.io.Serializable;
import java.net.URI;
import java.util.List;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

import com.algonquincollege.cst8277.utility.MyConstants;
import com.algonquincollege.cst8277.entity.CourseRegistration;
import com.algonquincollege.cst8277.entity.Course;
import com.algonquincollege.cst8277.entity.Student;
import com.algonquincollege.cst8277.entity.Professor;
import com.algonquincollege.cst8277.rest.resource.MyObjectMapperProvider;

@Named("courseRegistrationController")
@SessionScoped
public class CourseRegistrationController implements Serializable, MyConstants {

    private static final long serialVersionUID = 1L;

    @Inject
    protected FacesContext facesContext;

    @Inject
    protected LoginBean loginBean;

    protected List<CourseRegistration> registrations;

    // Input fields bound to JSF form
    protected int studentId;
    protected int courseId;
    protected int professorId;
    protected int year;       // added
    protected String semester;   // added
    protected boolean adding;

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

        client = ClientBuilder.newClient(new ClientConfig().register(MyObjectMapperProvider.class));
        webTarget = client.target(uri);

        loadRegistrations();
    }

    protected CourseRegistration newCourseRegistration = new CourseRegistration();

    public CourseRegistration getNewCourseRegistration() {
        return newCourseRegistration;
    }

    public void setNewCourseRegistration (CourseRegistration newCourseRegistration) {
        this.newCourseRegistration = newCourseRegistration;
    }
    
    public void loadRegistrations() {
        Response response = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .get();
        registrations = response.readEntity(new GenericType<List<CourseRegistration>>() {});
    }

    public String addRegistration() {
        CourseRegistration cr = new CourseRegistration();

        cr.setStudent(new Student());
        cr.getStudent().setId(studentId);

        cr.setCourse(new Course());
        cr.getCourse().setId(courseId);

        cr.setProfessor(new Professor());
        cr.getProfessor().setId(professorId);

        cr.setYear(year);           // assign year
        cr.setSemester(semester);   // assign semester

        Response response = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME)
                .request()
                .post(Entity.json(cr));

        if (response.getStatus() == 200 || response.getStatus() == 201) {
            CourseRegistration created = response.readEntity(CourseRegistration.class);
            registrations.add(created);
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Registration added successfully!", null));
        } else {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failed to add registration.", null));
        }
        this.newCourseRegistration = new CourseRegistration ();  // reset
        this.adding = false;

        return null;
    }

    public String deleteRegistration(CourseRegistration cr) {
        Response response = webTarget
                .register(auth)
                .path(COURSE_REGISTRATION_RESOURCE_NAME + "/" + cr.getStudent().getId() + "/" + cr.getCourse().getId())
                .request()
                .delete();

        if (response.getStatus() == 200) {
            registrations.remove(cr);
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Registration deleted successfully!", null));
        } else {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failed to delete registration.", null));
        }
        
        

        return null;
    }

    public List<CourseRegistration> getRegistrations() { return registrations; }

    // ===========================
    // Getters and Setters
    // ===========================
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }

    public int getCourseId() { return courseId; }
    public void setCourseId(int courseId) { this.courseId = courseId; }

    public int getProfessorId() { return professorId; }
    public void setProfessorId(int professorId) { this.professorId = professorId; }

    public int getYear() { return year; }             // added
    public void setYear(int year) { this.year = year; } // added

    public String getSemester() { return semester; }             // added
    public void setSemester(String semester) { this.semester = semester; } // added

    public boolean isAdding() { return adding; }
    public void setAdding(boolean adding) { this.adding = adding; }
    public void toggleAdding() { setAdding(!isAdding()); }

    public String refreshForm() {
        loadRegistrations();
        return MAIN_PAGE_REDIRECT;
    }
}
