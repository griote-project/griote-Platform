package com.grioteproject.platform.site.api;

import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.paging.PageQuery;
import com.grioteproject.platform.shared.paging.Paged;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;
import com.grioteproject.platform.site.application.MediaLibraryService;
import com.grioteproject.platform.site.application.SiteChanges;
import com.grioteproject.platform.site.application.SiteContentService;
import com.grioteproject.platform.site.domain.model.MediaImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {SiteController.class, MediaController.class})
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class SiteApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private SiteContentService site;
    @MockitoBean
    private MediaLibraryService library;

    private static RequestPostProcessor as(long id, String role) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", role))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static MediaImage image() {
        return new MediaImage(5L, "/api/files/a.webp", "Campus", "image/webp", 12, 1L, Instant.parse("2026-06-01T10:00:00Z"));
    }

    @Test
    @DisplayName("any visitor reads the changed values of the site")
    void entriesArePublic() throws Exception {
        when(site.listEntries()).thenReturn(Map.of("home.hero.title", "Bonjour"));

        mvc.perform(get("/api/site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['home.hero.title']").value("Bonjour"));
    }

    @Test
    @DisplayName("only an admin changes the site; a null value travels as a reset")
    void writesAreTheTeams() throws Exception {
        String body = "{\"entries\":{\"home.hero.title\":null}}";

        mvc.perform(patch("/api/site").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/site").with(as(3, "AUTHOR")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/site").with(as(1, "ADMIN")).contentType(MediaType.APPLICATION_JSON).content("{\"entries\":{}}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/site").with(as(1, "ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        Map<String, String> expected = new HashMap<>();
        expected.put("home.hero.title", null);
        verify(site).apply(new SiteChanges(expected), 1L);
    }

    @Test
    @DisplayName("the library is closed to everyone but admins")
    void libraryIsTheTeams() throws Exception {
        mvc.perform(get("/api/site/media")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/site/media").with(as(3, "USER"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/site/media/5").with(as(3, "USER"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("an admin browses, uploads, and is told why a picture in use stays")
    void library() throws Exception {
        when(library.list(eq("dak"), any())).thenReturn(new Paged<>(List.of(image()), 0, 24, 1));
        when(library.upload(any(), eq("Campus"), eq(1L))).thenReturn(image());
        doThrow(new ConflictException("Affichée sur le site")).when(library).delete(5L);

        mvc.perform(get("/api/site/media?search=dak").with(as(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].image_id").value(5))
                .andExpect(jsonPath("$.content[0].url").value("/api/files/a.webp"))
                .andExpect(jsonPath("$.totalElements").value(1));
        verify(library).list("dak", new PageQuery(0, 24));
        mvc.perform(multipart("/api/site/media").file(new MockMultipartFile("image", "a.webp", "image/webp", new byte[]{1}))
                        .param("name", "Campus").with(as(1, "ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Campus"));
        mvc.perform(delete("/api/site/media/5").with(as(1, "ADMIN"))).andExpect(status().isConflict());
    }
}
