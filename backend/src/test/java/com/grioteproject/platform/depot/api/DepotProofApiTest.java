package com.grioteproject.platform.depot.api;

import com.grioteproject.platform.depot.application.DepotProofService;
import com.grioteproject.platform.depot.application.ProofDownload;
import com.grioteproject.platform.depot.domain.model.DepotProof;
import com.grioteproject.platform.depot.domain.model.ProofKind;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;
import com.grioteproject.platform.storage.domain.Upload;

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

import java.io.ByteArrayInputStream;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DepotProofController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class DepotProofApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DepotProofService proofs;

    private static RequestPostProcessor member(long id) {
        return jwt().jwt(token -> token.subject(String.valueOf(id)).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static DepotProof proof() {
        return DepotProof.builder().id(9L).depotId(5L).kind(ProofKind.IDENTITY).storageKey("secret-key").filename("cni.pdf")
                .fileType("application/pdf").fileSize(3L).createdAt(Instant.parse("2026-05-01T10:00:00Z")).build();
    }

    @Test
    @DisplayName("every proof route needs a sign-in, none is public")
    void noProofRouteIsPublic() throws Exception {
        mvc.perform(get("/api/depots/5/proofs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/depots/5/proofs/9/download")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/depots/5/proofs").file(new MockMultipartFile("proof", "a.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/depots/5/proofs/9")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("a proof is uploaded with its kind and the consent, and the response never carries the storage key")
    void uploads() throws Exception {
        when(proofs.add(any(), eq(5L), any(), any(), eq(true))).thenReturn(proof());

        mvc.perform(multipart("/api/depots/5/proofs").file(new MockMultipartFile("proof", "cni.pdf", "application/pdf", new byte[]{1, 2, 3}))
                        .param("kind", "identity").param("consent", "true").with(member(3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.proof_id").value(9))
                .andExpect(jsonPath("$.kind").value("IDENTITY"))
                .andExpect(jsonPath("$.filename").value("cni.pdf"))
                .andExpect(jsonPath("$.storageKey").doesNotExist())
                .andExpect(jsonPath("$.storage_key").doesNotExist());

        ArgumentCaptor<Upload> upload = ArgumentCaptor.forClass(Upload.class);
        verify(proofs).add(any(), eq(5L), eq(ProofKind.IDENTITY), upload.capture(), eq(true));
        assertThat(upload.getValue().originalName()).isEqualTo("cni.pdf");
    }

    @Test
    @DisplayName("a missing consent reaches the use case as false, an unknown kind is a 400")
    void consentAndKind() throws Exception {
        when(proofs.add(any(), eq(5L), any(), any(), eq(false))).thenThrow(
                new com.grioteproject.platform.shared.exception.BadRequestException("Vous devez accepter."));

        mvc.perform(multipart("/api/depots/5/proofs").file(new MockMultipartFile("proof", "cni.pdf", "application/pdf", new byte[]{1}))
                        .param("kind", "IDENTITY").with(member(3)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/depots/5/proofs").param("kind", "passeport").param("consent", "true").with(member(3)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("a proof downloads as an attachment that no cache keeps and no browser sniffs")
    void downloadsPrivately() throws Exception {
        when(proofs.requireDownload(any(), eq(5L), eq(9L)))
                .thenReturn(new ProofDownload("cni.pdf", "application/pdf", 3, new ByteArrayInputStream(new byte[]{1, 2, 3})));

        mvc.perform(get("/api/depots/5/proofs/9/download").with(member(3)))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }
}
