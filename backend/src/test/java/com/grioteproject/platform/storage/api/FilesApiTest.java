package com.grioteproject.platform.storage.api;

import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;
import com.grioteproject.platform.storage.domain.StorageService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = FilesController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class FilesApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private StorageService storage;

    private void stored(String key, String type, String body) {
        byte[] bytes = body.getBytes();
        when(storage.read(key)).thenReturn(Optional.of(new StorageService.StoredObject(new ByteArrayInputStream(bytes), type, bytes.length)));
    }

    @Test
    @DisplayName("a picture is shown as is, locked down and kept by browsers for good")
    void servesAPicture() throws Exception {
        stored("a.png", "image/png", "png");

        mvc.perform(get("/api/files/a.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; sandbox"))
                .andExpect(header().string("Cache-Control", "public, max-age=31536000, immutable"))
                .andExpect(header().doesNotExist("Content-Disposition"));
    }

    @Test
    @DisplayName("a script stored under a picture's name is a download, never a page")
    void servesAScriptAsADownload() throws Exception {
        stored("b.svg", "image/svg+xml", "<svg onload=alert(1)/>");
        stored("c.html", "text/html", "<script>alert(1)</script>");

        mvc.perform(get("/api/files/b.svg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/octet-stream"))
                .andExpect(header().string("Content-Disposition", "attachment"));
        mvc.perform(get("/api/files/c.html"))
                .andExpect(content().contentType("application/octet-stream"))
                .andExpect(header().string("Content-Disposition", "attachment"));
    }

    @Test
    @DisplayName("an unknown key is a plain 404")
    void unknown() throws Exception {
        when(storage.read("zzz")).thenReturn(Optional.empty());

        mvc.perform(get("/api/files/zzz")).andExpect(status().isNotFound());
    }
}
