package com.algonquincollege.cst8277.jsf;

import java.io.Serializable;
import java.net.URI;
import java.util.Iterator;
import java.util.List;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.logging.LoggingFeature;

import com.algonquincollege.cst8277.entity.Professor;
import com.algonquincollege.cst8277.entity.StudentClub;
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

@Named("studentClubController")
@SessionScoped
public class StudentClubController implements Serializable, MyConstants {

    private static final long serialVersionUID = 1L;

    @Inject
    protected FacesContext facesContext;

    @Inject
    protected ExternalContext externalContext;

    @Inject
    protected ServletContext sc;

    @Inject
    protected LoginBean loginBean;

    protected List<StudentClub> clubs;
    protected boolean adding;

    static URI uri;
    static HttpAuthenticationFeature auth;
    protected Client client;
    protected WebTarget webTarget;

    public StudentClubController() {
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

        loadStudentClubs();
    }

    protected StudentClub newStudentClub = new StudentClub();

    public StudentClub getNewStudentClub() {
        return newStudentClub;
    }

    public void setNewStudentClub(StudentClub newStudentClub) {
        this.newStudentClub = newStudentClub;
    }
    
    // ---------------------------------------------
    // LOAD LIST
    // ---------------------------------------------
    public void loadStudentClubs() {
        Response response = webTarget
                .register(auth)
                .path(STUDENT_CLUB_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .get();

        clubs = response.readEntity(new GenericType<List<StudentClub>>() {});
    }

    public List<StudentClub> getStudentClubs() {
        return clubs;
    }

    // ---------------------------------------------
    // ADDING STATE
    // ---------------------------------------------
    public boolean isAdding() {
        return adding;
    }

    public void setAdding(boolean adding) {
        this.adding = adding;
    }

    public void toggleAdding() {
        this.adding = !this.adding;
    }

    // ---------------------------------------------
    // EDIT MODE
    // ---------------------------------------------
    public String editClub(StudentClub club) {
        club.setEditable(true);
        return null;
    }

    public String cancelUpdate(StudentClub club) {
        club.setEditable(false);
        return null;
    }

    // ---------------------------------------------
    // UPDATE CLUB (PUT)
    // ---------------------------------------------
    public String updateClub(StudentClub club) {

        Response response = webTarget
                .register(auth)
                .path(STUDENT_CLUB_RESOURCE_NAME + "/" + club.getId())
                .request(MediaType.APPLICATION_JSON)
                .put(Entity.json(club));

        StudentClub updated = response.readEntity(StudentClub.class);
        updated.setEditable(false);

        int idx = clubs.indexOf(club);
        clubs.set(idx, updated);

        return null;
    }

    // ---------------------------------------------
    // DELETE CLUB (DELETE)
    // ---------------------------------------------
    public String deleteClub(int clubId) {

        Response getResponse = webTarget
                .register(auth)
                .path(STUDENT_CLUB_RESOURCE_NAME + "/" + clubId)
                .request(MediaType.APPLICATION_JSON)
                .get();

        if (getResponse.getStatus() != 200) {
            return null;
        }

        StudentClub toDelete = getResponse.readEntity(StudentClub.class);

        Response delResponse = webTarget
                .register(auth)
                .path(STUDENT_CLUB_RESOURCE_NAME + "/" + toDelete.getId())
                .request(MediaType.APPLICATION_JSON)
                .delete();

        clubs.remove(toDelete);

        return null;
    }

    // ---------------------------------------------
    // CREATE NEW CLUB (POST)
    // ---------------------------------------------
    public String addNewClub(StudentClub newClub) {

        Response response = webTarget
                .register(auth)
                .path(STUDENT_CLUB_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .post(Entity.json(newClub));

        StudentClub created = response.readEntity(StudentClub.class);
        clubs.add(created);
        
        this.newStudentClub = new StudentClub ();  // reset
        this.adding = false;

        return null;
    }

    // ---------------------------------------------
    // REFRESH
    // ---------------------------------------------
    public String refreshClubForm() {

        Iterator<FacesMessage> it = facesContext.getMessages();
        while (it.hasNext()) {
            it.remove();
        }

        loadStudentClubs();
        return MAIN_PAGE_REDIRECT;
        }
}