package com.grioteproject.platform.depot.api.dto;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.depot.application.DepotView;
import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.StoredFiles;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * A depot in the snake_case shape of the frontend. The preview image is given under both names the
 * interface has used ({@code preview_image}, {@code cover_image_url}). The owner is a name, never an email.
 * The supervisor's address and the date of the rights declaration are filled for the owner and admins only.
 */
public record DepotResponse(
        @JsonProperty("depot_id") Long depotId,
        @JsonProperty("owner_id") Long ownerId,
        @JsonProperty("category_id") Long categoryId,
        String title,
        String slug,
        String description,
        @JsonProperty("preview_image") String previewImage,
        @JsonProperty("cover_image_url") String coverImageUrl,
        String status,
        @JsonProperty("rejection_reason") String rejectionReason,
        String level,
        @JsonProperty("institution_type") String institutionType,
        String institution,
        String discipline,
        @JsonProperty("defense_year") Integer defenseYear,
        String language,
        String supervisor,
        String kind,
        @JsonProperty("research_unit") String researchUnit,
        String doi,
        String venue,
        @JsonProperty("supervisor_email") String supervisorEmail,
        @JsonProperty("rights_confirmed_at") Instant rightsConfirmedAt,
        boolean downloadable,
        @JsonProperty("view_count") long viewCount,
        @JsonProperty("download_count") long downloadCount,
        @JsonProperty("total_size") long totalSize,
        @JsonProperty("published_at") Instant publishedAt,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        OwnerRef owner,
        CategoryRef category,
        List<TagRef> tags,
        List<DocumentResponse> documents) {

    public record OwnerRef(@JsonProperty("user_id") Long userId, @JsonProperty("first_name") String firstName,
                           @JsonProperty("last_name") String lastName, Set<DepotKind> badges) {
    }

    public record CategoryRef(@JsonProperty("category_id") Long categoryId, String name, String slug) {
    }

    public record TagRef(@JsonProperty("tag_id") Long tagId, String name, String slug) {
    }

    /** What anyone may read. */
    public static DepotResponse of(DepotView view) {
        return of(view, false);
    }

    /** The same, with what only the depositor and the team may read when the viewer is one of them. */
    public static DepotResponse of(DepotView view, Viewer viewer) {
        return of(view, viewer.canEdit(view.depot().getOwnerId()));
    }

    private static DepotResponse of(DepotView view, boolean insider) {
        Depot depot = view.depot();
        AcademicDetails details = depot.getDetails();
        Category category = view.category();
        String cover = StoredFiles.publicPath(depot.getCoverImage());
        return new DepotResponse(depot.getId(), depot.getOwnerId(), depot.getCategoryId(), depot.getTitle(), depot.getSlug(),
                depot.getDescription(), cover, cover, depot.getReview().status().name(), depot.getReview().rejectionReason(),
                label(details.level()), label(details.institutionType()), details.institution(), details.discipline(),
                details.defenseYear(), details.language(), details.supervisor(),
                depot.getKind().name(), details.researchUnit(), details.doi(), details.venue(),
                insider ? depot.getSupervisorEmail() : null, insider ? depot.getRightsConfirmedAt() : null,
                depot.isDownloadable(), depot.getViewCount(), depot.getDownloadCount(), depot.totalSize(), depot.getReview().publishedAt(),
                depot.getCreatedAt(), depot.getUpdatedAt(), owner(view),
                category == null ? null : new CategoryRef(category.getId(), category.getName(), category.getSlug()),
                view.tags().stream().map(DepotResponse::tag).toList(),
                depot.getDocuments().stream().map(document -> DocumentResponse.of(document)).toList());
    }

    private static OwnerRef owner(DepotView view) {
        AccountSummary owner = view.owner();
        return owner == null ? null : new OwnerRef(owner.id(), owner.firstName(), owner.lastName(), view.ownerBadges());
    }

    private static TagRef tag(Tag tag) {
        return new TagRef(tag.getId(), tag.getName(), tag.getSlug());
    }

    private static String label(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
