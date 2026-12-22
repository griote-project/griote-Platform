package com.grioteproject.platform.taxonomy.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** A free word attached to depots and articles. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Tag {

    private Long id;

    private String name;

    private String slug;

    /** The member who added it, until an admin reviews it; null for what the team created. */
    private Long proposedBy;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
