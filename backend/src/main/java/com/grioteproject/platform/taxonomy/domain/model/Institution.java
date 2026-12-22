package com.grioteproject.platform.taxonomy.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** A university or school where a thesis is defended. Admin-managed; members add the ones that are missing. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Institution {

    private Long id;

    private String name;

    /** The short name people use, such as UY1; optional. */
    private String acronym;

    private String slug;

    private InstitutionKind kind;

    /** The member who added it, until an admin reviews it; null for what the team created. */
    private Long proposedBy;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
