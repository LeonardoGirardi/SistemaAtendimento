package com.girardi.helpdesk.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.girardi.helpdesk.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Exercises the whole stack against a real PostgreSQL: HTTP, JWT security,
 * Flyway-managed schema and Hibernate mapping included.
 *
 * <p>The desktop application had no tests at all.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {"helpdesk.admin.password=itest-admin-pw", "helpdesk.demo-data=true"})
@TestMethodOrder(MethodOrderer.DisplayName.class)
class ApiIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    // ------------------------------------------------------------- helpers

    private String register(String username) throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"username":"%s","email":"%s@test.io","password":"Password123"}
                                """
                                        .formatted(username, username)))
                .andExpect(status().isCreated());
        return login(username, "Password123");
    }

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return json.readTree(body).get("accessToken").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private JsonNode tree(String body) throws Exception {
        return json.readTree(body);
    }

    // ------------------------------------------------------------- the journey

    @Test
    @DisplayName("01 - a client registers, opens a ticket, and an agent resolves it")
    void fullJourney() throws Exception {
        String client = register("journey_client");
        String admin = login("admin", "itest-admin-pw");

        // Client opens a ticket; it must land in OPEN.
        String created = mvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"subject":"Printer will not connect",
                                 "description":"It stopped responding after the firmware update."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdByUsername").value("journey_client"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String ticketId = tree(created).get("id").asText();

        // Client attaches a file and gets the same bytes back.
        byte[] pdf = "%PDF-1.4 invoice".getBytes();
        String attachment = mvc.perform(multipart("/api/tickets/{id}/attachments", ticketId)
                        .file(new MockMultipartFile("file", "invoice.pdf", "application/pdf", pdf))
                        .header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename").value("invoice.pdf"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String attachmentId = tree(attachment).get("id").asText();

        byte[] downloaded = mvc.perform(get("/api/attachments/{id}/download", attachmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(downloaded).isEqualTo(pdf);

        // Agent replies: the ticket is claimed and advances to IN_PROGRESS.
        mvc.perform(post("/api/tickets/{id}/interactions", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Please power-cycle it and tell me what the panel shows."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fromSupport").value(true));

        mvc.perform(get("/api/tickets/{id}", ticketId).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.supportUsername").value("admin"));

        // Client replies; the thread reads in order.
        mvc.perform(post("/api/tickets/{id}/interactions", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Done, the panel shows error E04."}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/tickets/{id}/interactions", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fromSupport").value(true))
                .andExpect(jsonPath("$[1].fromSupport").value(false));

        // Agent closes it.
        mvc.perform(patch("/api/tickets/{id}/status", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"CLOSED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // The central rule: a closed ticket is read-only.
        mvc.perform(post("/api/tickets/{id}/interactions", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"one more thing"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("CLOSED")));

        // And the status filter reflects it.
        mvc.perform(get("/api/tickets?status=CLOSED").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/tickets?status=OPEN").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("02 - a client cannot reach another client's ticket by id")
    void ownershipIsEnforcedAcrossClients() throws Exception {
        String owner = register("owner_client");
        String intruder = register("intruder_client");

        String created = mvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"subject":"Private billing question",
                                 "description":"This must never be visible to another client."}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String ticketId = tree(created).get("id").asText();

        mvc.perform(get("/api/tickets/{id}", ticketId).header(HttpHeaders.AUTHORIZATION, bearer(intruder)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tickets/{id}/interactions", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(intruder)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/tickets/{id}/interactions", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(intruder))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"can I see this?"}
                                """))
                .andExpect(status().isForbidden());

        // It also stays out of the intruder's own list.
        mvc.perform(get("/api/tickets").header(HttpHeaders.AUTHORIZATION, bearer(intruder)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("03 - role boundaries hold")
    void roleBoundaries() throws Exception {
        String client = register("role_client");
        String admin = login("admin", "itest-admin-pw");

        // Only agents change status, list users and write FAQ entries.
        mvc.perform(get("/api/users/clients").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/faqs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"May a client write this?","answer":"No, it must be refused."}
                                """))
                .andExpect(status().isForbidden());

        // Only clients open tickets.
        mvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject":"Agent authored","description":"An agent must not open a ticket."}
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/users/clients").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/faqs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"question":"How long until a reply?","answer":"Agents respond within one business day."}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("04 - the API refuses anonymous callers and bad tokens")
    void authenticationIsRequired() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/faqs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tickets").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"nobody","password":"Password123"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("05 - validation and duplicate accounts are rejected with field detail")
    void validationRules() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"x","email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        register("dupe_client");
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"username":"dupe_client","email":"different@test.io","password":"Password123"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("06 - the seeded FAQ is readable and the admin account exists")
    void seededData() throws Exception {
        String client = register("faq_reader");

        mvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(login("admin", "itest-admin-pw"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountType").value("ADMIN"))
                .andExpect(jsonPath("$.username").value("admin"));
    }
}
