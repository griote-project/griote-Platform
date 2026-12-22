package com.grioteproject.platform.taxonomy.api;

import com.grioteproject.platform.shared.security.CurrentAccount;
import com.grioteproject.platform.taxonomy.api.dto.InstitutionRequest;
import com.grioteproject.platform.taxonomy.api.dto.InstitutionResponse;
import com.grioteproject.platform.taxonomy.api.dto.OkResponse;
import com.grioteproject.platform.taxonomy.application.InstitutionService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Reading is public; the back office writes, and a signed-in member may add a school that is missing. */
@RestController
public class InstitutionController {

    private final InstitutionService institutions;

    InstitutionController(InstitutionService institutions) {
        this.institutions = institutions;
    }

    @GetMapping("/api/institutions")
    public List<InstitutionResponse> list() {
        return institutions.listInstitutions().stream().map(InstitutionResponse::of).toList();
    }

    @PostMapping("/api/institutions/proposals")
    @ResponseStatus(HttpStatus.CREATED)
    public InstitutionResponse propose(@Valid @RequestBody InstitutionRequest request, Authentication authentication) {
        return InstitutionResponse.of(institutions.proposeInstitution(CurrentAccount.id(authentication), request.name(), request.kind()));
    }

    @PostMapping("/api/institutions")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public InstitutionResponse create(@Valid @RequestBody InstitutionRequest request) {
        return InstitutionResponse.of(institutions.createInstitution(request.toChanges()));
    }

    @PatchMapping("/api/institutions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public InstitutionResponse update(@PathVariable Long id, @Valid @RequestBody InstitutionRequest request) {
        return InstitutionResponse.of(institutions.updateInstitution(id, request.toChanges()));
    }

    @DeleteMapping("/api/institutions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public OkResponse delete(@PathVariable Long id) {
        institutions.deleteInstitution(id);
        return new OkResponse(true);
    }
}
