package com.grioteproject.platform.content.api;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.content.application.AnnouncementService;
import com.grioteproject.platform.content.application.AnnouncementView;
import com.grioteproject.platform.content.application.ArticleDraft;
import com.grioteproject.platform.content.application.ArticleFilter;
import com.grioteproject.platform.content.application.ArticleReviewService;
import com.grioteproject.platform.content.application.ArticleService;
import com.grioteproject.platform.content.application.ArticleView;
import com.grioteproject.platform.content.domain.model.Announcement;
import com.grioteproject.platform.content.domain.model.Article;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Viewer;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ArticleController.class, AnnouncementController.class})
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class ContentApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ArticleService articles;
    @MockitoBean
    private ArticleReviewService reviews;
    @MockitoBean
    private AnnouncementService announcements;

    private static RequestPostProcessor member(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor admin(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "ADMIN"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static ArticleView articleView() {
        Article article = Article.builder().id(7L).authorId(3L).title("Titre").slug("titre").content("<p>x</p>")
                .readTimeMinutes(2).createdAt(Instant.parse("2026-01-01T00:00:00Z")).updatedAt(Instant.parse("2026-01-01T00:00:00Z")).build();
        AccountSummary author = new AccountSummary(3L, "awa@example.com", "Awa", "Diop", Role.USER, true, Instant.now(), Instant.now());
        return new ArticleView(article, author, null, new ArrayList<>());
    }

    @Test
    @DisplayName("visitors read the article list as visitors, and the response has the frontend's snake_case shape without the author's email")
    void visitorsListArticles() throws Exception {
        when(articles.list(any(), any())).thenReturn(List.of(articleView()));

        mvc.perform(get("/api/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].article_id").value(7))
                .andExpect(jsonPath("$[0].read_time_minutes").value(2))
                .andExpect(jsonPath("$[0].author.first_name").value("Awa"))
                .andExpect(jsonPath("$[0].author.email").doesNotExist());

        ArgumentCaptor<Viewer> viewer = ArgumentCaptor.forClass(Viewer.class);
        verify(articles).list(viewer.capture(), eq(ArticleFilter.none()));
        assertThat(viewer.getValue()).isEqualTo(Viewer.anonymous());
    }

    @Test
    @DisplayName("the count answers {count}, and a visitor may ask")
    void count() throws Exception {
        when(articles.count(any(), any())).thenReturn(4L);

        mvc.perform(get("/api/articles/count?status=PUBLISHED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(4));
    }

    @Test
    @DisplayName("an unknown status or kind or a malformed id in a filter is a 400")
    void badFilters() throws Exception {
        mvc.perform(get("/api/articles?kind=poetry")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/articles?status=done")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/articles?category_id=abc")).andExpect(status().isBadRequest());
        verifyNoInteractions(articles);
    }

    @Test
    @DisplayName("the articles one wrote are the team's to list")
    void mine() throws Exception {
        mvc.perform(get("/api/articles/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/articles/mine").with(member(3))).andExpect(status().isForbidden());

        when(articles.list(any(), any())).thenReturn(List.of());
        mvc.perform(get("/api/articles/mine").with(admin(3))).andExpect(status().isOk());

        verify(articles).list(eq(new Viewer(3L, true)), eq(new ArticleFilter(null, 3L, null, null)));
    }

    @Test
    @DisplayName("writing an article is for the team: the admin becomes the author and the status is the service's to judge")
    void createArticle() throws Exception {
        when(articles.create(any(), any(), any())).thenReturn(articleView());
        MockMultipartFile cover = new MockMultipartFile("cover", "c.png", "image/png", new byte[]{1});

        mvc.perform(multipart("/api/articles").param("title", "Titre")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/articles").param("title", "Titre").with(member(3))).andExpect(status().isForbidden());
        verifyNoInteractions(articles);
        mvc.perform(multipart("/api/articles").file(cover).param("title", "Titre").param("content", "<p>x</p>")
                        .param("category_id", "2").param("kind", "training").param("tags", "[1,2]").param("status", "pending").with(admin(3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.article_id").value(7));

        ArgumentCaptor<ArticleDraft> draft = ArgumentCaptor.forClass(ArticleDraft.class);
        verify(articles).create(eq(new Viewer(3L, true)), draft.capture(), any());
        assertThat(draft.getValue().title()).isEqualTo("Titre");
        assertThat(draft.getValue().categoryId()).isEqualTo(2L);
        assertThat(draft.getValue().tagIds()).containsExactly(1L, 2L);
        assertThat(draft.getValue().kind()).isEqualTo(com.grioteproject.platform.content.domain.model.ArticleKind.TRAINING);
        assertThat(draft.getValue().status()).isEqualTo(ReviewStatus.PENDING);
    }

    @Test
    @DisplayName("an article that does not exist or is hidden is a 404")
    void notFound() throws Exception {
        when(articles.read(any(), eq(9L))).thenThrow(new NotFoundException("Article", "id", 9L));

        mvc.perform(get("/api/articles/9")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("deleting and reviewing articles belong to admins")
    void adminOnlyArticleRoutes() throws Exception {
        mvc.perform(delete("/api/articles/7")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/articles/7").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/7/approve").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/7/reject").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/7/archive").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/7/unarchive").with(member(3))).andExpect(status().isForbidden());
        verifyNoInteractions(reviews);

        when(reviews.approve(7L)).thenReturn(articleView());
        mvc.perform(patch("/api/articles/7/approve").with(admin(1))).andExpect(status().isOk());
        mvc.perform(delete("/api/articles/7").with(admin(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());
        verify(articles).delete(eq(new Viewer(1L, true)), eq(7L));
    }

    @Test
    @DisplayName("a team member submits their own article through their own account")
    void submit() throws Exception {
        when(reviews.submit(3L, 7L)).thenReturn(articleView());

        mvc.perform(patch("/api/articles/7/submit")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/articles/7/submit").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/7/submit").with(admin(3))).andExpect(status().isOk());

        verify(reviews).submit(3L, 7L);
    }

    @Test
    @DisplayName("an admin rejects with a reason taken from the body")
    void reject() throws Exception {
        when(reviews.reject(eq(7L), any())).thenReturn(articleView());

        mvc.perform(patch("/api/articles/7/reject").with(admin(1)).contentType("application/json").content("{\"reason\":\"Trop court\"}"))
                .andExpect(status().isOk());

        verify(reviews).reject(7L, "Trop court");
    }

    @Test
    @DisplayName("published announcements are public; drafts answer 404 through the service")
    void publicAnnouncements() throws Exception {
        when(announcements.listPublished()).thenReturn(List.of());
        when(announcements.requireVisible(any(), eq(5L))).thenThrow(new NotFoundException("Annonce", "id", 5L));

        mvc.perform(get("/api/announcements")).andExpect(status().isOk());
        mvc.perform(get("/api/announcements/5")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("the back office list and every write on announcements belong to admins")
    void adminAnnouncements() throws Exception {
        mvc.perform(get("/api/announcements/admin/all")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/announcements/admin/all").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/announcements").param("title", "T").param("content", "C").with(member(3)))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/announcements/5/publish").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/announcements/5").with(member(3))).andExpect(status().isForbidden());
        verifyNoInteractions(announcements);

        when(announcements.listAll()).thenReturn(List.of());
        mvc.perform(get("/api/announcements/admin/all").with(admin(1))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("an admin creates an announcement with its flag and priority; a priority that is not a number is a 400")
    void createAnnouncement() throws Exception {
        Announcement saved = Announcement.builder().id(5L).authorId(1L).title("T").content("C").featured(true).priority(3).build();
        when(announcements.create(eq(1L), any(), any())).thenReturn(new AnnouncementView(saved, null));

        mvc.perform(multipart("/api/announcements").param("title", "T").param("content", "C")
                        .param("is_featured", "true").param("priority", "3").with(admin(1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.announcement_id").value(5))
                .andExpect(jsonPath("$.is_featured").value(true))
                .andExpect(jsonPath("$.priority").value(3));
        mvc.perform(multipart("/api/announcements").param("title", "T").param("content", "C").param("priority", "high").with(admin(1)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("an admin schedules with an ISO instant and takes it off again; a missing or unreadable date is a 400")
    void schedule() throws Exception {
        Instant at = Instant.parse("2027-01-05T08:00:00Z");
        Article article = articleView().article();
        article.setScheduledAt(at);
        when(reviews.schedule(7L, at)).thenReturn(new ArticleView(article, null, null, new ArrayList<>()));
        when(announcements.schedule(5L, at)).thenReturn(new AnnouncementView(
                Announcement.builder().id(5L).title("T").content("C").scheduledAt(at).build(), null));
        String body = "{\"scheduled_at\":\"2027-01-05T08:00:00Z\"}";

        mvc.perform(patch("/api/articles/7/schedule").with(member(3)).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/announcements/5/schedule").with(member(3)).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/articles/7/unschedule").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/announcements/5/unschedule").with(member(3))).andExpect(status().isForbidden());
        verifyNoInteractions(reviews, announcements);

        mvc.perform(patch("/api/articles/7/schedule").with(admin(1)).contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduled_at").value("2027-01-05T08:00:00Z"));
        mvc.perform(patch("/api/announcements/5/schedule").with(admin(1)).contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduled_at").value("2027-01-05T08:00:00Z"));
        mvc.perform(patch("/api/articles/7/schedule").with(admin(1)).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/announcements/5/schedule").with(admin(1)).contentType("application/json")
                        .content("{\"scheduled_at\":\"demain\"}"))
                .andExpect(status().isBadRequest());
    }
}
