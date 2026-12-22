package com.grioteproject.platform;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.PasswordHasher;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.support.PostgresIT;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole application, on real PostgreSQL, through its real filters: the one place where the
 * modules are proven to work together. It commits (a request is several transactions, and the
 * analytics writer has its own), so it starts and ends with an empty schema.
 */
@AutoConfigureMockMvc
class GrioteApplicationIT extends PostgresIT {

    private static final String PASSWORD = "Griote2024!x";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private AccountStore accounts;
    @Autowired
    private PasswordHasher hasher;
    @Autowired
    private JdbcClient jdbc;
    @MockitoBean
    private Mailer mailer;

    @BeforeEach
    @AfterEach
    void emptySchema() {
        resetSchema();
    }

    private void account(String email, Role role) {
        accounts.save(Account.builder().email(email).passwordHash(hasher.hash(PASSWORD)).firstName("Awa").lastName("Diop")
                .role(role).emailVerified(true).build());
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private long events(String where) {
        return jdbc.sql("SELECT count(*) FROM analytics_events WHERE " + where).query(Long.class).single();
    }

    @Test
    @DisplayName("the team writes an article, a colleague publishes it, a visitor reads it, and the dashboards show it all")
    void articleThroughTheWholeStack() throws Exception {
        account("member@example.com", Role.USER);
        account("writer@example.com", Role.ADMIN);
        account("admin@example.com", Role.ADMIN);
        String member = "Bearer " + login("member@example.com");
        String writer = "Bearer " + login("writer@example.com");
        String admin = "Bearer " + login("admin@example.com");

        mvc.perform(multipart("/api/articles").param("title", "Mon premier article").param("content", "<p>x</p>")
                .header("Authorization", member)).andExpect(status().isForbidden());

        String created = mvc.perform(multipart("/api/articles").param("title", "Mon premier article")
                        .param("content", "<p>Bonjour tout le monde</p>").param("status", "PENDING")
                        .header("Authorization", writer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.author.first_name").value("Awa"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.article_id");

        mvc.perform(get("/api/articles/" + id)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/articles/" + id + "/approve").header("Authorization", member)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/" + id + "/approve").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));

        mvc.perform(get("/api/articles/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.view_count").value(1));
        mvc.perform(get("/api/articles/count")).andExpect(jsonPath("$.count").value(1));
        mvc.perform(get("/api/articles/mine").header("Authorization", writer)).andExpect(jsonPath("$[0].article_id").value(id));

        // Requests are recorded after the response, on another thread.
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(events("event_type = 'login'")).isEqualTo(3);
            assertThat(events("event_type = 'view' AND entity_type = 'article' AND entity_id = " + id)).isEqualTo(1);
            assertThat(events("event_type = 'api_request' AND (metadata->>'status_code')::int = 404")).isEqualTo(1);
            assertThat(events("event_type = 'api_request' AND (metadata->>'status_code')::int = 403")).isEqualTo(2);
        });

        mvc.perform(get("/api/analytics/overview").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEvents7d").isNumber());
        mvc.perform(get("/api/analytics/top/articles?days=7").header("Authorization", admin))
                .andExpect(jsonPath("$[0].article_id").value(id))
                .andExpect(jsonPath("$[0].title").value("Mon premier article"))
                .andExpect(jsonPath("$[0].view_count").value(1));
        mvc.perform(get("/api/analytics/errors/recent").header("Authorization", admin))
                .andExpect(jsonPath("$[?(@.status_code=='404')].path").isNotEmpty());
        mvc.perform(get("/api/stats/dashboard").header("Authorization", admin))
                .andExpect(jsonPath("$.totalUsers").value(3))
                .andExpect(jsonPath("$.verifiedUsers").value(3))
                .andExpect(jsonPath("$.roles.length()").value(2));
    }

    @Test
    @DisplayName("the dashboards stay closed to visitors and members, and the public lists are open")
    void access() throws Exception {
        account("member@example.com", Role.USER);
        String member = "Bearer " + login("member@example.com");

        mvc.perform(get("/api/stats/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/stats/dashboard").header("Authorization", member)).andExpect(status().isForbidden());
        mvc.perform(get("/api/analytics/overview").header("Authorization", member)).andExpect(status().isForbidden());
        mvc.perform(get("/api/depots")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/announcements")).andExpect(status().isOk());
        mvc.perform(get("/api/categories")).andExpect(status().isOk());
        mvc.perform(get("/api/articles/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("a member can propose a field or a keyword but not manage them, and a visitor can do neither")
    void membersProposeTaxonomy() throws Exception {
        account("member@example.com", Role.USER);
        String member = "Bearer " + login("member@example.com");
        String body = "{\"name\":\"Informatique quantique\"}";

        mvc.perform(post("/api/categories/proposals").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/categories").header("Authorization", member).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/categories/proposals").header("Authorization", member).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.proposed").value(true));
        mvc.perform(post("/api/institutions").header("Authorization", member).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"type\":\"PUBLIC\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/institutions/proposals").header("Authorization", member).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Institut de Test\",\"type\":\"private\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.proposed").value(true)).andExpect(jsonPath("$.type").value("PRIVATE"));
        mvc.perform(get("/api/institutions")).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.name=='Institut de Test')]").isNotEmpty());
        mvc.perform(post("/api/tags/proposals").header("Authorization", member).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Rust\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.proposed").value(true));
    }

    @Test
    @DisplayName("a failed sign-in is refused, recorded as a request, and not as a sign-in")
    void failedLogin() throws Exception {
        account("member@example.com", Role.USER);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"member@example.com\",\"password\":\"wrong-Password1\"}"))
                .andExpect(status().isBadRequest());

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(events("event_type = 'api_request' AND (metadata->>'status_code')::int = 400")).isEqualTo(1));
        assertThat(events("event_type = 'login'")).isZero();
    }
}
