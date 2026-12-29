package com.grioteproject.platform.depot.api;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.application.DepotChanges;
import com.grioteproject.platform.depot.application.DepotDocumentService;
import com.grioteproject.platform.depot.application.DepotDraft;
import com.grioteproject.platform.depot.application.DepotReviewService;
import com.grioteproject.platform.depot.application.DepotService;
import com.grioteproject.platform.depot.application.DepotView;
import com.grioteproject.platform.depot.application.DocumentDownload;
import com.grioteproject.platform.depot.application.ReviewChecklist;
import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.InstitutionType;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Reviewed;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.ArrayList;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DepotController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class DepotApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DepotService depots;
    @MockitoBean
    private DepotReviewService reviews;
    @MockitoBean
    private DepotDocumentService documents;

    private static RequestPostProcessor member(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor admin(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "ADMIN"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static DepotView view(AcademicDetails details) {
        Depot depot = Depot.builder().id(5L).ownerId(3L).title("Titre").slug("titre").details(details)
                .review(new Reviewed(ReviewStatus.DRAFT, null, null)).build();
        return new DepotView(depot, null, new ArrayList<>(),
                new AccountSummary(3L, "awa@example.com", "Awa", "Ndiaye", Role.USER, true, null, null), Set.of(DepotKind.PUBLICATION));
    }

    @Test
    @DisplayName("the academic fields of the form reach the use case under their snake_case names")
    void createReadsTheDetails() throws Exception {
        when(depots.create(eq(3L), any(), any(), any())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(multipart("/api/depots").param("title", "Titre").param("level", "master")
                        .param("institution_type", "PRIVATE").param("institution", "ISTDI")
                        .param("discipline", "Droit").param("defense_year", "2022").param("language", "Français")
                        .param("supervisor", "Pr. Ngono").with(member(3)))
                .andExpect(status().isCreated());

        ArgumentCaptor<DepotDraft> draft = ArgumentCaptor.forClass(DepotDraft.class);
        verify(depots).create(eq(3L), draft.capture(), any(), any());
        assertThat(draft.getValue().details()).isEqualTo(new AcademicDetails(AcademicLevel.MASTER, InstitutionType.PRIVATE,
                "ISTDI", "Droit", 2022, "Français", "Pr. Ngono"));
    }

    @Test
    @DisplayName("an update sends only the fields the form carries, the others stay empty in the changes")
    void updateReadsPartialDetails() throws Exception {
        when(depots.update(any(), eq(5L), any(), any(), any())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(multipart(HttpMethod.PUT, "/api/depots/5").param("discipline", "Droit privé").with(member(3)))
                .andExpect(status().isOk());

        ArgumentCaptor<DepotChanges> changes = ArgumentCaptor.forClass(DepotChanges.class);
        verify(depots).update(any(), eq(5L), changes.capture(), any(), any());
        assertThat(changes.getValue().details())
                .isEqualTo(new AcademicDetails(null, null, null, "Droit privé", null, null, null));
    }

    @Test
    @DisplayName("an unknown level or a year that is not a number is a 400 and never reaches the use case")
    void refusesInvalidDetails() throws Exception {
        mvc.perform(multipart("/api/depots").param("title", "T").param("level", "licence").with(member(3)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/depots").param("title", "T").param("defense_year", "dernière").with(member(3)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(depots);
    }

    @Test
    @DisplayName("the response shows the academic details")
    void responseShowsTheDetails() throws Exception {
        when(depots.read(any(), eq(5L))).thenReturn(view(new AcademicDetails(AcademicLevel.MASTER, null, "UY1", null,
                2019, "Français", null)));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/depots/5").with(member(3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value("MASTER"))
                .andExpect(jsonPath("$.institution").value("UY1"))
                .andExpect(jsonPath("$.defense_year").value(2019))
                .andExpect(jsonPath("$.institution_type").isEmpty())
                .andExpect(jsonPath("$.owner.first_name").value("Awa"))
                .andExpect(jsonPath("$.owner.email").doesNotExist());
    }

    @Test
    @DisplayName("a work is found by the words of its address as by its id")
    void readsBySlug() throws Exception {
        when(depots.readBySlug(any(), eq("titre"))).thenReturn(view(AcademicDetails.none()));

        mvc.perform(get("/api/depots/titre")).andExpect(status().isOk())
                .andExpect(jsonPath("$.depot_id").value(5)).andExpect(jsonPath("$.downloadable").value(true));
    }

    @Test
    @DisplayName("allowing or forbidding downloads asks for a signed-in member and an explicit choice")
    void choosesDownloads() throws Exception {
        mvc.perform(patch("/api/depots/5/downloadable").contentType("application/json").content("{\"downloadable\":false}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/depots/5/downloadable").with(member(3)).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/depots/5/downloadable").with(member(3)).contentType("application/json").content("{\"downloadable\":false}"))
                .andExpect(status().isNoContent());
        verify(documents).allowDownloads(new Viewer(3L, false), 5L, false);
    }

    @Test
    @DisplayName("the supervisor's address and the rights declaration are for the owner and admins, never for a visitor, another member or a list")
    void supervisorAddressIsNotPublic() throws Exception {
        DepotView stored = view(AcademicDetails.none());
        long owner = stored.depot().getOwnerId();
        stored.depot().setSupervisorEmail("prof@univ.cm");
        stored.depot().setRightsConfirmedAt(java.time.Instant.parse("2026-12-28T10:00:00Z"));
        when(depots.read(any(), eq(5L))).thenReturn(stored);
        when(depots.list(any(), any())).thenReturn(java.util.List.of(stored));

        mvc.perform(get("/api/depots/5")).andExpect(status().isOk())
                .andExpect(jsonPath("$.supervisor_email").isEmpty()).andExpect(jsonPath("$.rights_confirmed_at").isEmpty());
        mvc.perform(get("/api/depots/5").with(member(owner + 1))).andExpect(jsonPath("$.supervisor_email").isEmpty());
        mvc.perform(get("/api/depots").with(admin(1))).andExpect(jsonPath("$[0].supervisor_email").isEmpty());
        mvc.perform(get("/api/depots/5").with(member(owner))).andExpect(jsonPath("$.supervisor_email").value("prof@univ.cm"));
        mvc.perform(get("/api/depots/5").with(admin(99))).andExpect(jsonPath("$.supervisor_email").value("prof@univ.cm"))
                .andExpect(jsonPath("$.rights_confirmed_at").value("2026-12-28T10:00:00Z"));
    }

    @Test
    @DisplayName("a field missing from a JSON body reads as not ticked, never as a malformed request")
    void missingTicksAreFalse() throws Exception {
        when(reviews.submit(any(), any(), org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(view(AcademicDetails.none()));
        when(reviews.approve(any(), any(), any())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(patch("/api/depots/5/submit").with(member(3)).contentType("application/json").content("{}")).andExpect(status().isOk());
        verify(reviews).submit(3L, 5L, false);
        mvc.perform(patch("/api/depots/5/approve").with(admin(1)).contentType("application/json").content("{\"identity_checked\":true}"))
                .andExpect(status().isOk());
        verify(reviews).approve(1L, 5L, new com.grioteproject.platform.depot.application.ReviewChecklist(true, false, false));
    }

    @Test
    @DisplayName("a submission carries the declaration of its author, and none when the body is missing")
    void submitCarriesTheDeclaration() throws Exception {
        when(reviews.submit(any(), any(), org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(patch("/api/depots/5/submit").with(member(3)).contentType("application/json").content("{\"rights_confirmed\":true}"))
                .andExpect(status().isOk());
        verify(reviews).submit(3L, 5L, true);
        mvc.perform(patch("/api/depots/5/submit").with(member(3))).andExpect(status().isOk());
        verify(reviews).submit(3L, 5L, false);
    }

    @Test
    @DisplayName("the readiness route tells the form what is missing, and only to someone signed in")
    void readinessListsWhatIsMissing() throws Exception {
        when(reviews.listMissingForReview(any(), eq(5L))).thenReturn(java.util.List.of("la discipline", "une pièce d'identité"));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/depots/5/readiness").with(member(3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ready").value(false))
                .andExpect(jsonPath("$.missing[0]").value("la discipline"))
                .andExpect(jsonPath("$.missing[1]").value("une pièce d'identité"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/depots/5/readiness"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("an admin approves with the checks they ticked, and the reviewer is the signed-in account")
    void approveCarriesTheChecks() throws Exception {
        when(reviews.approve(eq(1L), eq(5L), any())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(patch("/api/depots/5/approve").with(admin(1)).contentType("application/json")
                        .content("{\"identity_checked\":true,\"proofs_checked\":true,\"originality_checked\":false}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ReviewChecklist> checks = ArgumentCaptor.forClass(ReviewChecklist.class);
        verify(reviews).approve(eq(1L), eq(5L), checks.capture());
        assertThat(checks.getValue()).isEqualTo(new ReviewChecklist(true, true, false));
    }

    @Test
    @DisplayName("approving without a body means nothing was checked")
    void approveWithoutABodyChecksNothing() throws Exception {
        when(reviews.approve(eq(1L), eq(5L), any())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(patch("/api/depots/5/approve").with(admin(1))).andExpect(status().isOk());

        verify(reviews).approve(1L, 5L, ReviewChecklist.none());
    }

    @Test
    @DisplayName("deciding on a thesis is for admins only, members get a 403")
    void membersCannotDecide() throws Exception {
        mvc.perform(patch("/api/depots/5/approve").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/depots/5/reject").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/depots/5/request-changes").with(member(3))).andExpect(status().isForbidden());

        verifyNoInteractions(reviews);
    }

    @Test
    @DisplayName("an admin asks for changes with a note")
    void requestChangesCarriesTheNote() throws Exception {
        when(reviews.requestChanges(eq(1L), eq(5L), any())).thenReturn(view(AcademicDetails.none()));

        mvc.perform(patch("/api/depots/5/request-changes").with(admin(1)).contentType("application/json")
                        .content("{\"reason\":\"Joignez la page de garde\"}"))
                .andExpect(status().isOk());

        verify(reviews).requestChanges(1L, 5L, "Joignez la page de garde");
    }

    @Test
    @DisplayName("the description of a thesis is public but its full text asks for a signed-in member, and is served privately")
    void fullTextIsForMembers() throws Exception {
        when(documents.download(any(), eq(5L), eq(9L))).thenReturn(
                new DocumentDownload("these.pdf", "application/pdf", 3, new java.io.ByteArrayInputStream(new byte[]{1, 2, 3})));

        mvc.perform(get("/api/depots/5/documents/9/download")).andExpect(status().isUnauthorized());
        verifyNoInteractions(documents);

        mvc.perform(get("/api/depots/5/documents/9/download").with(member(3)))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
        verify(documents).download(new Viewer(3L, false), 5L, 9L);
    }

    @Test
    @DisplayName("the online reader asks for a signed-in member too, and never goes through the counted download")
    void readingIsForMembers() throws Exception {
        when(documents.open(any(), eq(5L), eq(9L))).thenReturn(
                new DocumentDownload("these.pdf", "application/pdf", 3, new java.io.ByteArrayInputStream(new byte[]{1, 2, 3})));

        mvc.perform(get("/api/depots/5/documents/9/content")).andExpect(status().isUnauthorized());
        verifyNoInteractions(documents);

        mvc.perform(get("/api/depots/5/documents/9/content").with(member(3)))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private"))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
        verify(documents).open(new Viewer(3L, false), 5L, 9L);
    }

    @Test
    @DisplayName("a member asks for a ticket, then the browser saves the file from a plain link without a token")
    void downloadLink() throws Exception {
        when(documents.issueTicket(any(), eq(5L), eq(9L))).thenReturn("t.1");
        when(documents.downloadWith("t.1", 5L, 9L)).thenReturn(
                new DocumentDownload("thèse.pdf", "application/pdf", 3, new java.io.ByteArrayInputStream(new byte[]{1, 2, 3})));

        mvc.perform(post("/api/depots/5/documents/9/download-ticket")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/depots/5/documents/9/download-ticket").with(member(3)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ticket").value("t.1"));
        verify(documents).issueTicket(new Viewer(3L, false), 5L, 9L);

        mvc.perform(get("/api/depots/5/documents/9/file").param("ticket", "t.1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment;")))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
    }
}
