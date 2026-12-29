package com.grioteproject.platform.seo.api;

import com.grioteproject.platform.seo.application.SeoCatalog;
import com.grioteproject.platform.seo.application.SharePreviews;
import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SeoController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {"app.jwt.secret=0123456789abcdef0123456789abcdef0123456789", "app.site.url=https://example.org/"})
class SeoApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private SeoCatalog catalog;
    @MockitoBean
    private SharePreviews previews;

    private static SeoPage thesis(String title) {
        return new SeoPage(SeoKind.DEPOT, 5L, title, "Un mémoire sur la cybersécurité.", "/api/files/covers/5.webp",
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-02T00:00:00Z"), "Awa Diop", "Cybersécurité",
                List.of("ids", "ml"), "Université de Yaoundé I");
    }

    @Test
    @DisplayName("robots.txt is public, keeps private areas out, welcomes assistants and names the sitemap of the site")
    void robots() throws Exception {
        mvc.perform(get("/api/seo/robots"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Disallow: /admin")))
                .andExpect(content().string(containsString("Disallow: /mon-compte")))
                .andExpect(content().string(containsString("User-agent: GPTBot")))
                .andExpect(content().string(containsString("User-agent: ClaudeBot")))
                .andExpect(content().string(containsString("Sitemap: https://example.org/sitemap.xml")));
    }

    @Test
    @DisplayName("the sitemap lists the fixed pages and every published page, and never a sign-in page")
    void sitemap() throws Exception {
        when(catalog.listPages()).thenReturn(List.of(thesis("Détection")));

        mvc.perform(get("/api/seo/sitemap"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=300")))
                .andExpect(content().string(containsString("<loc>https://example.org/</loc>")))
                .andExpect(content().string(containsString("<loc>https://example.org/mentions-legales</loc>")))
                .andExpect(content().string(containsString("<loc>https://example.org/depots/5</loc><lastmod>2026-12-02</lastmod>")))
                .andExpect(content().string(not(containsString("/connexion"))));
    }

    @Test
    @DisplayName("llms.txt describes the site to assistants and links its latest pages")
    void llms() throws Exception {
        when(catalog.listPages()).thenReturn(List.of(thesis("Détection")));

        mvc.perform(get("/api/seo/llms"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("# Griote Project")))
                .andExpect(content().string(containsString("- [Détection](https://example.org/depots/5): Un mémoire sur la cybersécurité.")));
    }

    @Test
    @DisplayName("a published page gets its own title, description, image, canonical address and structured data")
    void snapshot() throws Exception {
        when(catalog.findPage(SeoKind.DEPOT, "5")).thenReturn(Optional.of(thesis("Détection d'intrusions")));

        mvc.perform(get("/api/seo/depots/5"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Détection d&#39;intrusions — Griote Project</title>")))
                .andExpect(content().string(containsString("<link rel=\"canonical\" href=\"https://example.org/depots/5\">")))
                .andExpect(content().string(containsString("property=\"og:image\" content=\"https://example.org/api/files/covers/5.webp\"")))
                .andExpect(content().string(containsString("name=\"twitter:card\" content=\"summary_large_image\"")))
                .andExpect(content().string(containsString("\"@type\":\"Thesis\"")))
                .andExpect(content().string(containsString("Awa Diop")));
    }

    @Test
    @DisplayName("a title cannot close the page's own markup")
    void escapesTheTitle() throws Exception {
        when(catalog.findPage(SeoKind.DEPOT, "5")).thenReturn(Optional.of(thesis("</script><script>alert(1)</script>\"><img src=x>")));

        mvc.perform(get("/api/seo/depots/5"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert"))))
                .andExpect(content().string(not(containsString("<img src=x>"))));
    }

    @Test
    @DisplayName("an unpublished, unknown or misspelt page is a 404")
    void unknown() throws Exception {
        when(catalog.findPage(SeoKind.DEPOT, "6")).thenReturn(Optional.empty());

        mvc.perform(get("/api/seo/depots/6")).andExpect(status().isNotFound());
        mvc.perform(get("/api/seo/comptes/1")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("the picture of a shared link is public and kept a day; an unknown page has none")
    void image() throws Exception {
        when(previews.findImage(SeoKind.DEPOT, "5")).thenReturn(Optional.of(new byte[]{1, 2}));

        mvc.perform(get("/api/seo/depots/5/image")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Cache-Control", containsString("max-age=86400")));
        mvc.perform(get("/api/seo/depots/6/image")).andExpect(status().isNotFound());
    }
}
