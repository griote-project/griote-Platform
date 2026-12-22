package com.grioteproject.platform.taxonomy.api.dto;

import com.grioteproject.platform.shared.web.FormFields;
import com.grioteproject.platform.taxonomy.application.InstitutionChanges;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;

import jakarta.validation.constraints.Size;

/** Used to create, to propose and to update: on an update a missing field stays as it is. */
public record InstitutionRequest(@Size(max = 255) String name, @Size(max = 30) String acronym, @Size(max = 20) String type) {

    public InstitutionKind kind() {
        return FormFields.choice(type, InstitutionKind.class, "type");
    }

    public InstitutionChanges toChanges() {
        return new InstitutionChanges(name, acronym, kind());
    }
}
