package com.grioteproject.platform.taxonomy.api.dto;

import com.grioteproject.platform.taxonomy.domain.model.Institution;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record InstitutionResponse(
        @JsonProperty("institution_id") Long institutionId,
        String name,
        String acronym,
        String slug,
        /** PUBLIC or PRIVATE, the values a thesis stores as its institution type. */
        String type,
        /** Added by a member and not reviewed by the team yet. */
        boolean proposed,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt) {

    public static InstitutionResponse of(Institution institution) {
        return new InstitutionResponse(institution.getId(), institution.getName(), institution.getAcronym(), institution.getSlug(),
                institution.getKind().name(), institution.getProposedBy() != null, institution.getCreatedAt(), institution.getUpdatedAt());
    }
}
