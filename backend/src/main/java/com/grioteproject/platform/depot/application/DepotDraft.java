package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.SupervisorEmail;
import com.grioteproject.platform.shared.publication.ReviewStatus;

import java.util.List;

/**
 * What a member gives to create a depot. A depot always starts as a draft ({@code status} is kept only to
 * refuse anything else); missing {@code details} mean none given yet.
 */
public record DepotDraft(String title, String description, Long categoryId, List<Long> tagIds,
                         AcademicDetails details, ReviewStatus status, DepotKind kind, String supervisorEmail) {

    public DepotDraft {
        if (details == null) details = AcademicDetails.none();
        if (kind == null) kind = DepotKind.THESIS;
        supervisorEmail = SupervisorEmail.clean(supervisorEmail);
    }

    public DepotDraft(String title, String description, Long categoryId, List<Long> tagIds, AcademicDetails details,
                      ReviewStatus status, DepotKind kind) {
        this(title, description, categoryId, tagIds, details, status, kind, null);
    }

    /** A thesis. */
    public DepotDraft(String title, String description, Long categoryId, List<Long> tagIds, AcademicDetails details,
                      ReviewStatus status) {
        this(title, description, categoryId, tagIds, details, status, DepotKind.THESIS, null);
    }
}
