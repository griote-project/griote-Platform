package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.publication.ReviewStatus;

/**
 * Filters of the depot list. {@code everything} lifts the visibility rule (admins); otherwise
 * only published depots and those owned by {@code visibleTo} are returned.
 */
public record DepotSearch(Long ownerId, Long categoryId, ReviewStatus status, AcademicLevel level, boolean everything,
                          Long visibleTo, DepotKind kind) {

    public DepotSearch(Long ownerId, Long categoryId, ReviewStatus status, AcademicLevel level, boolean everything,
                       Long visibleTo) {
        this(ownerId, categoryId, status, level, everything, visibleTo, null);
    }
}
