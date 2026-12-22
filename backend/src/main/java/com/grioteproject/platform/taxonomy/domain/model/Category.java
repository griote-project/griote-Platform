package com.grioteproject.platform.taxonomy.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** The one theme a depot or an article belongs to. Admin-managed, renamed over time. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    private Long id;

    private String name;

    private String slug;

    private String description;

    /** A hex colour such as #C48B1A, for the badge the interface draws. */
    private String color;

    /** The member who added it, until an admin reviews it; null for what the team created. */
    private Long proposedBy;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
