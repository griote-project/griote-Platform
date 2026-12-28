package com.grioteproject.platform.content.api;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.content.application.CommentService;
import com.grioteproject.platform.content.application.CommentView;
import com.grioteproject.platform.content.application.ReportedCommentView;
import com.grioteproject.platform.content.domain.model.Comment;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;
import com.grioteproject.platform.shared.paging.PageQuery;
import com.grioteproject.platform.shared.paging.Paged;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CommentController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class CommentApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CommentService comments;

    private static RequestPostProcessor member(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor admin(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "ADMIN"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static CommentView view() {
        AccountSummary author = new AccountSummary(3L, "awa@example.com", "Awa", "Diop", Role.USER, true, Instant.now(), Instant.now());
        return new CommentView(new Comment(11L, 7L, 3L, "Bravo", Instant.parse("2026-06-01T10:00:00Z")), author, Set.of(DepotKind.THESIS));
    }

    @Test
    @DisplayName("anyone reads the comments of an article, in a page, without the author's email")
    void listIsPublic() throws Exception {
        when(comments.list(eq(7L), any())).thenReturn(new Paged<>(List.of(view()), 0, 20, 1));

        mvc.perform(get("/api/articles/7/comments?page=1&limit=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].comment_id").value(11))
                .andExpect(jsonPath("$.content[0].content").value("Bravo"))
                .andExpect(jsonPath("$.content[0].author.first_name").value("Awa"))
                .andExpect(jsonPath("$.content[0].author.badges[0]").value("THESIS"))
                .andExpect(jsonPath("$.content[0].author.email").doesNotExist())
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(comments).list(7L, new PageQuery(0, 20));
    }

    @Test
    @DisplayName("commenting needs a signed-in member and a non-empty text; too fast is a 429")
    void add() throws Exception {
        when(comments.add(3L, 7L, "Bravo")).thenReturn(view());

        mvc.perform(post("/api/articles/7/comments").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Bravo\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/articles/7/comments").with(member(3)).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/articles/7/comments").with(member(3)).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Bravo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comment_id").value(11));

        when(comments.add(3L, 7L, "Encore")).thenThrow(new TooManyRequestsException("Doucement"));
        mvc.perform(post("/api/articles/7/comments").with(member(3)).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Encore\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    @DisplayName("deleting and reporting need to be signed in; the service decides who may delete")
    void deleteAndReport() throws Exception {
        mvc.perform(delete("/api/comments/11")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/comments/11/report")).andExpect(status().isUnauthorized());
        verifyNoInteractions(comments);

        mvc.perform(delete("/api/comments/11").with(member(3))).andExpect(status().isOk());
        mvc.perform(post("/api/comments/11/report").with(member(4)).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Insulte\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/comments/11/report").with(member(4))).andExpect(status().isOk());

        verify(comments).delete(new Viewer(3L, false), 11L);
        verify(comments).report(4L, 11L, "Insulte");
        verify(comments).report(4L, 11L, null);
    }

    @Test
    @DisplayName("the moderation queue and its dismissal belong to admins")
    void moderation() throws Exception {
        mvc.perform(get("/api/comments/reported")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/comments/reported").with(member(3))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/comments/11/dismiss-reports").with(member(3))).andExpect(status().isForbidden());
        verifyNoInteractions(comments);

        when(comments.listReported(any())).thenReturn(new Paged<>(List.of(new ReportedCommentView(view(), 2, "Insulte")), 0, 20, 1));
        mvc.perform(get("/api/comments/reported").with(admin(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].reports").value(2))
                .andExpect(jsonPath("$.content[0].last_reason").value("Insulte"));
        mvc.perform(patch("/api/comments/11/dismiss-reports").with(admin(1))).andExpect(status().isOk());

        verify(comments).dismissReports(11L);
    }
}
