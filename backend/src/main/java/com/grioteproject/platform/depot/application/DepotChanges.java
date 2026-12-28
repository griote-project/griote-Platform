package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.AcademicDetails;

import java.util.List;

/**
 * A null field stays as it is; a given tag list replaces the current one. Of the {@code details}, only
 * the fields given replace the current ones. A blank {@code supervisorEmail} removes the address.
 */
public record DepotChanges(String title, String description, Long categoryId, List<Long> tagIds,
                           AcademicDetails details, String supervisorEmail) {

    public DepotChanges {
        if (details == null) details = AcademicDetails.none();
    }

    public DepotChanges(String title, String description, Long categoryId, List<Long> tagIds, AcademicDetails details) {
        this(title, description, categoryId, tagIds, details, null);
    }
}
