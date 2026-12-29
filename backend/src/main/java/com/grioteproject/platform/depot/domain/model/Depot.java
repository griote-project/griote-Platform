package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.publication.Reviewed;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A deposit of documents by a member. The aggregate holds its tags (by id) and its documents; the
 * category is referenced by id. Its state in the review is a {@link Reviewed}, shared with articles.
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Depot {

    private Long id;

    private Long ownerId;

    private Long categoryId;

    private String title;

    private String slug;

    private String description;

    @Builder.Default
    private DepotKind kind = DepotKind.THESIS;

    /** A path under /api/files, or null when the depot has no preview image. */
    private String coverImage;

    @Builder.Default
    private AcademicDetails details = AcademicDetails.none();

    /** Read by the depositor and the team only: it belongs to someone who never signed up. */
    private String supervisorEmail;

    /** When the depositor last declared holding the rights and the supervisor's agreement; null if never asked. */
    private Instant rightsConfirmedAt;

    /** Whether readers may save the files; if not, they read the pages on the site. The author's choice, at any time. */
    @Builder.Default
    private boolean downloadable = true;

    @Builder.Default
    private Reviewed review = Reviewed.draft();

    @Builder.Default
    private Verification verification = Verification.none();

    private long viewCount;

    private long downloadCount;

    @Builder.Default
    private List<Long> tagIds = new ArrayList<>();

    @Builder.Default
    private List<DepotDocument> documents = new ArrayList<>();

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    public boolean isPublished() {
        return review.isPublished();
    }

    public long totalSize() {
        return documents.stream().map(DepotDocument::getFileSize).filter(size -> size != null).mapToLong(Long::longValue).sum();
    }

    /** A thesis is read as a PDF: any other file is only an appendix. */
    public boolean hasFullText() {
        return documents.stream().anyMatch(document -> "pdf".equals(document.fileExtension()));
    }

    /** What a reviewer needs and the member has not given yet, in French, in the order of the form. */
    public List<String> missingForReview() {
        List<String> missing = new ArrayList<>(details.missing(kind));
        if (description == null) missing.add("le résumé");
        if (!hasFullText()) missing.add(kind == DepotKind.PUBLICATION ? "le texte au format PDF" : "le mémoire au format PDF");
        return missing;
    }
}
