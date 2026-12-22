package com.grioteproject.platform.taxonomy.api.dto;

import com.grioteproject.platform.taxonomy.domain.model.Tag;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record TagResponse(
        @JsonProperty("tag_id") Long tagId,
        String name,
        String slug,
        /** Added by a member and not reviewed by the team yet. */
        boolean proposed,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt) {

    public static TagResponse of(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getSlug(), tag.getProposedBy() != null, tag.getCreatedAt(), tag.getUpdatedAt());
    }
}
