package com.grioteproject.platform.shared.exception;

import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ValidationLanguageTest.Form.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class,
        GlobalExceptionHandler.class, ValidationLanguageTest.Form.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class ValidationLanguageTest {

    /** A field with no message of its own, as most requests have. */
    record Name(@NotBlank String name) {
    }

    @RestController
    static class Form {
        @PostMapping("/test/name")
        void submit(@Valid @RequestBody Name name) {
        }
    }

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("a refused field is explained in French, whatever language the browser asks for")
    void answersInFrench() throws Exception {
        mvc.perform(post("/test/name").with(jwt()).header(HttpHeaders.ACCEPT_LANGUAGE, "en-US")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").value("ne doit pas être vide"));
    }
}
