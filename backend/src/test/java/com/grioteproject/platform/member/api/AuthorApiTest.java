package com.grioteproject.platform.member.api;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.member.application.AuthorService;
import com.grioteproject.platform.member.application.AuthorView;
import com.grioteproject.platform.member.domain.model.MemberProfile;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;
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
import java.time.LocalDate;
import java.util.Set;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthorController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class AuthorApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AuthorService authors;

    private static RequestPostProcessor member(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Test
    @DisplayName("anyone reads an author's page; the email is there only when they chose it, never the birth date or the role")
    void publicProfile() throws Exception {
        AccountSummary account = new AccountSummary(5L, "awa@example.com", "Awa", "Diop", Role.AUTHOR, true, Instant.parse("2026-01-01T00:00:00Z"), Instant.now());
        MemberProfile profile = MemberProfile.builder().accountId(5L).bio("Historienne").country("Cameroun")
                .dateOfBirth(LocalDate.of(1990, 1, 1)).build();
        when(authors.find(5L)).thenReturn(new AuthorView(account, profile, Set.of(DepotKind.THESIS)));

        mvc.perform(get("/api/authors/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(5))
                .andExpect(jsonPath("$.first_name").value("Awa"))
                .andExpect(jsonPath("$.bio").value("Historienne"))
                .andExpect(jsonPath("$.verified_author").value(true))
                .andExpect(jsonPath("$.contactable").value(true))
                .andExpect(jsonPath("$.badges[0]").value("THESIS"))
                .andExpect(jsonPath("$.email").isEmpty())
                .andExpect(jsonPath("$.date_of_birth").doesNotExist())
                .andExpect(jsonPath("$.role").doesNotExist());

        profile.setEmailPublic(true);
        mvc.perform(get("/api/authors/5")).andExpect(jsonPath("$.email").value("awa@example.com"));
    }

    @Test
    @DisplayName("someone who is not a verified author is a 404")
    void notAnAuthor() throws Exception {
        when(authors.find(6L)).thenThrow(new NotFoundException("Auteur", "id", 6L));

        mvc.perform(get("/api/authors/6")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("writing to an author needs a signed-in member and a message; too often is a 429")
    void contact() throws Exception {
        mvc.perform(post("/api/authors/5/contact").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Bonjour\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/authors/5/contact").with(member(3)).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\" \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authors);

        mvc.perform(post("/api/authors/5/contact").with(member(3)).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Bonjour\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());
        verify(authors).contact(3L, 5L, "Bonjour");

        doThrow(new TooManyRequestsException("Doucement")).when(authors).contact(3L, 5L, "Encore");
        mvc.perform(post("/api/authors/5/contact").with(member(3)).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Encore\"}"))
                .andExpect(status().isTooManyRequests());
    }
}
