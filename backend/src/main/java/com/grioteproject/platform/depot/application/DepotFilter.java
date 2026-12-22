package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.shared.publication.ReviewStatus;

/** What a depot list is narrowed to; what the viewer may see is decided by the service, not here. */
public record DepotFilter(ReviewStatus status, Long ownerId, Long categoryId, AcademicLevel level, DepotKind kind) {

    public DepotFilter(ReviewStatus status, Long ownerId, Long categoryId, AcademicLevel level) {
        this(status, ownerId, categoryId, level, null);
    }

    public static DepotFilter none() {
        return new DepotFilter(null, null, null, null, null);
    }
}
