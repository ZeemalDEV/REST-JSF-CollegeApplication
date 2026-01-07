package com.algonquincollege.cst8277.jsf;

import java.io.Serializable;
import java.net.URI;
import java.util.Iterator;
import java.util.List;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.logging.LoggingFeature;

import com.algonquincollege.cst8277.entity.Course;
import com.algonquincollege.cst8277.entity.Professor;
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

@Named("professorController")
@SessionScoped
public class ProfessorController implements Serializable, MyConstants {

    private static final long serialVersionUID = 1L;

    @Inject
    protected FacesContext facesContext;

    @Inject
    protected ExternalContext externalContext;

    @Inject
    protected ServletContext sc;

    @Inject
    protected LoginBean loginBean;

    protected List<Professor> professors;
    protected List<String> listOfDegrees;
    protected boolean adding;

    static URI uri;
    static HttpAuthenticationFeature auth;
    protected Client client;
    protected WebTarget webTarget;

    public ProfessorController() {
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

        loadProfessors();
    }
    
    protected Professor newProfessor = new Professor();

    public Professor getNewProfessor() {
        return newProfessor;
    }

    public void setNewProfessor(Professor newProfessor) {
        this.newProfessor = newProfessor;
    }

    // -----------------------------------------------
    // LOAD LIST
    // -----------------------------------------------
    public void loadProfessors() {
        Response response = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .get();

        professors = response.readEntity(new GenericType<List<Professor>>() {});
    }

    public List<Professor> getProfessors() {
        return professors;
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
    public String editProfessor(Professor p) {
        p.setEditable(true);
        return null;
    }

    public String cancelUpdate(Professor p) {
        p.setEditable(false);
        return null;
    }

    // -----------------------------------------------
    // UPDATE PROFESSOR (PUT)
    // -----------------------------------------------
    public String updateProfessor(Professor p) {

        Response response = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME + "/" + p.getId())
                .request(MediaType.APPLICATION_JSON)
                .put(Entity.json(p));

        Professor updated = response.readEntity(Professor.class);
        updated.setEditable(false);

        int idx = professors.indexOf(p);
        professors.set(idx, updated);

        return null;
    }

    // -----------------------------------------------
    // DELETE PROFESSOR (DELETE)
    // -----------------------------------------------
    public String deleteProfessor(int professorId) {

        Response getResponse = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME + "/" + professorId)
                .request(MediaType.APPLICATION_JSON)
                .get();

        if (getResponse.getStatus() != 200) {
            return null;
        }

        Professor toDelete = getResponse.readEntity(Professor.class);

        Response delResponse = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME + "/" + toDelete.getId())
                .request(MediaType.APPLICATION_JSON)
                .delete();

        professors.remove(toDelete);

        return null;
    }

    // -----------------------------------------------
    // CREATE NEW PROFESSOR (POST)
    // -----------------------------------------------
    public String addNewProfessor(Professor newProf) {

        Response response = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME)
                .request(MediaType.APPLICATION_JSON)
                .post(Entity.json(newProf));

        Professor created = response.readEntity(Professor.class);
        professors.add(created);
        
        this.newProfessor = new Professor();  // reset
        this.adding = false;

        return null;
    }

    // -----------------------------------------------
    // REFRESH
    // -----------------------------------------------
    public String refreshProfessorForm() {

        Iterator<FacesMessage> it = facesContext.getMessages();
        while (it.hasNext()) {
            it.remove();
        }

        loadProfessors();
        return MAIN_PAGE_REDIRECT;
        }
    
    public List<String> getDegrees() {
        Response response = webTarget
                .register(auth)
                .path(PROFESSOR_RESOURCE_NAME + DEGREE_RESOURCE_PATH)
                .request()
                .get();

        listOfDegrees = response.readEntity(new GenericType<List<String>>() {});
        return listOfDegrees;
    }
    
}