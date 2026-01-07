/********************************************************************************************************
 * File:  ClubMembershipController.java
 * CST 8277 – JSF Controller for Club Membership Registration
 *******************************************************************************************************/
package com.algonquincollege.cst8277.jsf;

import java.io.Serializable;
import java.net.URI;
import java.util.Iterator;
import java.util.List;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.logging.LoggingFeature;

import com.algonquincollege.cst8277.entity.StudentClub;
import com.algonquincollege.cst8277.rest.resource.MyObjectMapperProvider;
import com.algonquincollege.cst8277.utility.MyConstants;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ExternalContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.ServletContext;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

@Named("clubMembershipController")
@SessionScoped
public class ClubMembershipController implements Serializable, MyConstants {
    private static final long serialVersionUID = 1L;

    // JSF injections
    @Inject
    protected FacesContext facesContext;

    @Inject
    protected ExternalContext externalContext;

    @Inject
    protected ServletContext sc;

    @Inject
    protected LoginBean loginBean;

    // Data
    protected List<StudentClub> clubsForStudent;
    protected Integer selectedStudentId;
    protected Integer selectedClubId;

    // JAX-RS Client
    static URI uri;
    static HttpAuthenticationFeature auth;
    protected Client client;
    protected WebTarget webTarget;

    public ClubMembershipController() {}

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
                        .register(new LoggingFeature()));

        webTarget = client.target(uri);
    }

    // ================
    // LOAD MEMBERSHIPS
    // ================
    public void loadMemberships() {
        if (selectedStudentId == null) return;

        Response response = webTarget
                .register(auth)
                .path("student/" + selectedStudentId + "/clubs")
                .request()
                .get();

        clubsForStudent = response.readEntity(new GenericType<List<StudentClub>>() {});
    }

    public List<StudentClub> getClubsForStudent() {
        return clubsForStudent;
    }

    // ================
    // ADD MEMBERSHIP
    // ================
    public String addMembership() {
        if (selectedStudentId == null || selectedClubId == null)
            return null;

        Response response = webTarget
                .register(auth)
                .path("student/" + selectedStudentId + "/club/" + selectedClubId)
                .request()
                .post(null);  // no body required

        if (response.getStatus() == 200) {
            loadMemberships();
        }

        return null;
    }

    /* ===================
    DELETE MEMBERSHIP
     ===================
    public String removeMembership(int clubId) {
        Response response = webTarget
                .register(auth)
                .path("student/" + selectedStudentId + "/club/" + clubId)
                .request()
                .delete();

        if (response.getStatus() == 200) {
            loadMemberships();
        }

        return null;
    }*/

    // ================
    // REFRESH FORM
    // ================
    public String refreshForm() {
        Iterator<FacesMessage> it = facesContext.getMessages();
        while (it.hasNext()) it.remove();

        loadMemberships();
        return MAIN_PAGE_REDIRECT;
    }

    // ====================
    // GETTERS / SETTERS
    // ====================
    public Integer getSelectedStudentId() {
        return selectedStudentId;
    }

    public void setSelectedStudentId(Integer selectedStudentId) {
        this.selectedStudentId = selectedStudentId;
    }


    public Integer getSelectedClubId() {
        return selectedClubId;
    }

    public void setSelectedClubId(Integer selectedClubId) {
        this.selectedClubId = selectedClubId;
        }
}