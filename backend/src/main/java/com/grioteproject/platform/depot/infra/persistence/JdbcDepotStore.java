package com.grioteproject.platform.depot.infra.persistence;

import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DepotSearch;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.InstitutionType;
import com.grioteproject.platform.depot.domain.model.Verification;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Reviewed;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;
import static com.grioteproject.platform.shared.persistence.JdbcValues.enumOf;
import static com.grioteproject.platform.shared.persistence.JdbcValues.instant;
import static com.grioteproject.platform.shared.persistence.JdbcValues.intOrNull;
import static com.grioteproject.platform.shared.persistence.JdbcValues.longOrNull;
import static com.grioteproject.platform.shared.persistence.JdbcValues.name;

@Component
class JdbcDepotStore implements DepotStore {

    private static final String DEPOT_COLUMNS = """
            id, owner_id, category_id, title, slug, description, cover_image, status, rejection_reason,
            view_count, download_count, published_at, created_at, updated_at,
            level, institution_type, institution, discipline, defense_year, language, supervisor,
            kind, research_unit, doi, venue, supervisor_email, rights_confirmed_at, downloadable,
            reviewed_by, reviewed_at, identity_checked, proofs_checked, originality_checked""";

    private static final String DOCUMENT_COLUMNS = """
            id, depot_id, uploader_id, storage_key, filename, file_type, file_size, description,
            download_count, created_at, updated_at""";

    private static final RowMapper<Depot> DEPOT_ROW = (row, number) -> Depot.builder()
            .id(row.getLong("id"))
            .ownerId(row.getLong("owner_id"))
            .categoryId(longOrNull(row, "category_id"))
            .title(row.getString("title"))
            .slug(row.getString("slug"))
            .description(row.getString("description"))
            .coverImage(row.getString("cover_image"))
            .details(new AcademicDetails(enumOf(row, "level", AcademicLevel.class),
                    enumOf(row, "institution_type", InstitutionType.class), row.getString("institution"),
                    row.getString("discipline"), intOrNull(row, "defense_year"), row.getString("language"),
                    row.getString("supervisor"), row.getString("research_unit"), row.getString("doi"), row.getString("venue")))
            .kind(DepotKind.valueOf(row.getString("kind")))
            .supervisorEmail(row.getString("supervisor_email"))
            .rightsConfirmedAt(instant(row, "rights_confirmed_at"))
            .downloadable(row.getBoolean("downloadable"))
            .review(new Reviewed(enumOf(row, "status", ReviewStatus.class), row.getString("rejection_reason"),
                    instant(row, "published_at")))
            .verification(new Verification(longOrNull(row, "reviewed_by"), instant(row, "reviewed_at"),
                    row.getBoolean("identity_checked"), row.getBoolean("proofs_checked"), row.getBoolean("originality_checked")))
            .viewCount(row.getLong("view_count"))
            .downloadCount(row.getLong("download_count"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private static final RowMapper<DepotDocument> DOCUMENT_ROW = (row, number) -> DepotDocument.builder()
            .id(row.getLong("id"))
            .depotId(row.getLong("depot_id"))
            .uploaderId(row.getLong("uploader_id"))
            .storageKey(row.getString("storage_key"))
            .filename(row.getString("filename"))
            .fileType(row.getString("file_type"))
            .fileSize(longOrNull(row, "file_size"))
            .description(row.getString("description"))
            .downloadCount(row.getLong("download_count"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private final JdbcClient jdbc;

    JdbcDepotStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Depot> findById(Long id) {
        List<Depot> found = jdbc.sql("SELECT " + DEPOT_COLUMNS + " FROM depots WHERE id = :id").param("id", id).query(DEPOT_ROW).list();
        return found.isEmpty() ? Optional.empty() : Optional.of(withChildren(found).get(0));
    }

    @Override
    public Optional<Depot> findBySlug(String slug) {
        List<Depot> found = jdbc.sql("SELECT " + DEPOT_COLUMNS + " FROM depots WHERE slug = :slug").param("slug", slug).query(DEPOT_ROW).list();
        return found.isEmpty() ? Optional.empty() : Optional.of(withChildren(found).get(0));
    }

    @Override
    public void setDownloadable(Long depotId, boolean downloadable) {
        jdbc.sql("UPDATE depots SET downloadable = :downloadable WHERE id = :id")
                .param("downloadable", downloadable).param("id", depotId).update();
    }

    @Override
    public List<Depot> search(DepotSearch search) {
        List<String> clauses = new ArrayList<>();
        Map<String, Object> params = new HashMap<>();
        if (!search.everything()) {
            if (search.visibleTo() == null) {
                clauses.add("status = 'PUBLISHED'");
            } else {
                clauses.add("(status = 'PUBLISHED' OR owner_id = :visibleTo)");
                params.put("visibleTo", search.visibleTo());
            }
        }
        if (search.ownerId() != null) {
            clauses.add("owner_id = :owner");
            params.put("owner", search.ownerId());
        }
        if (search.categoryId() != null) {
            clauses.add("category_id = :category");
            params.put("category", search.categoryId());
        }
        if (search.level() != null) {
            clauses.add("level = :level");
            params.put("level", search.level().name());
        }
        if (search.kind() != null) {
            clauses.add("kind = :kind");
            params.put("kind", search.kind().name());
        }
        if (search.status() != null) {
            clauses.add("status = :status");
            params.put("status", search.status().name());
        }
        String where = clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        List<Depot> depots = jdbc.sql("SELECT " + DEPOT_COLUMNS + " FROM depots" + where + " ORDER BY created_at DESC, id DESC")
                .params(params).query(DEPOT_ROW).list();
        return withChildren(depots);
    }

    /** Tags and documents of all the depots at once: two queries, not two per depot. */
    private List<Depot> withChildren(List<Depot> depots) {
        if (depots.isEmpty()) return depots;
        Long[] ids = depots.stream().map(Depot::getId).toArray(Long[]::new);
        Map<Long, List<Long>> tags = new HashMap<>();
        jdbc.sql("SELECT depot_id, tag_id FROM depot_tags WHERE depot_id = ANY(:ids) ORDER BY tag_id")
                .param("ids", ids)
                .query((row, number) -> {
                    tags.computeIfAbsent(row.getLong("depot_id"), key -> new ArrayList<>()).add(row.getLong("tag_id"));
                    return null;
                }).list();
        Map<Long, List<DepotDocument>> documents = new HashMap<>();
        jdbc.sql("SELECT " + DOCUMENT_COLUMNS + " FROM documents WHERE depot_id = ANY(:ids) ORDER BY created_at DESC, id DESC")
                .param("ids", ids).query(DOCUMENT_ROW).list()
                .forEach(document -> documents.computeIfAbsent(document.getDepotId(), key -> new ArrayList<>()).add(document));
        depots.forEach(depot -> {
            depot.setTagIds(tags.getOrDefault(depot.getId(), new ArrayList<>()));
            depot.setDocuments(documents.getOrDefault(depot.getId(), new ArrayList<>()));
        });
        return depots;
    }

    @Override
    public boolean slugTaken(String slug) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM depots WHERE slug = :slug)").param("slug", slug).query(Boolean.class).single();
    }

    @Override
    public Depot save(Depot depot) {
        Map<String, Object> params = new HashMap<>();
        params.put("owner", depot.getOwnerId());
        params.put("category", depot.getCategoryId());
        params.put("title", depot.getTitle());
        params.put("description", depot.getDescription());
        params.put("cover", depot.getCoverImage());
        params.put("status", depot.getReview().status().name());
        params.put("reason", depot.getReview().rejectionReason());
        params.put("publishedAt", at(depot.getReview().publishedAt()));
        params.put("updatedAt", at(depot.getUpdatedAt()));
        AcademicDetails details = depot.getDetails();
        params.put("level", name(details.level()));
        params.put("institutionType", name(details.institutionType()));
        params.put("institution", details.institution());
        params.put("discipline", details.discipline());
        params.put("defenseYear", details.defenseYear());
        params.put("language", details.language());
        params.put("supervisor", details.supervisor());
        params.put("researchUnit", details.researchUnit());
        params.put("doi", details.doi());
        params.put("venue", details.venue());
        params.put("supervisorEmail", depot.getSupervisorEmail());
        params.put("rightsConfirmedAt", at(depot.getRightsConfirmedAt()));
        Verification verification = depot.getVerification();
        params.put("reviewedBy", verification.reviewedBy());
        params.put("reviewedAt", at(verification.reviewedAt()));
        params.put("identityChecked", verification.identityChecked());
        params.put("proofsChecked", verification.proofsChecked());
        params.put("originalityChecked", verification.originalityChecked());
        Long id = depot.getId();
        if (id == null) {
            params.put("slug", depot.getSlug());
            params.put("kind", depot.getKind().name());
            params.put("createdAt", at(depot.getCreatedAt()));
            id = jdbc.sql("""
                    INSERT INTO depots (owner_id, category_id, title, slug, description, cover_image, status,
                                        rejection_reason, published_at, created_at, updated_at, level,
                                        institution_type, institution, discipline, defense_year, language, supervisor,
                                        kind, research_unit, doi, venue, supervisor_email, rights_confirmed_at, reviewed_by, reviewed_at, identity_checked, proofs_checked, originality_checked)
                    VALUES (:owner, :category, :title, :slug, :description, :cover, :status, :reason, :publishedAt,
                            :createdAt, :updatedAt, :level, :institutionType, :institution, :discipline,
                            :defenseYear, :language, :supervisor, :kind, :researchUnit, :doi, :venue, :supervisorEmail, :rightsConfirmedAt, :reviewedBy, :reviewedAt, :identityChecked, :proofsChecked,
                            :originalityChecked)
                    RETURNING id""").params(params).query(Long.class).single();
        } else {
            params.put("id", id);
            // The slug never changes after creation: shared links keep working. Counters are
            // never written from here either, so a save holding an older copy cannot undo a count.
            int updated = jdbc.sql("""
                    UPDATE depots SET category_id = :category, title = :title, description = :description,
                           cover_image = :cover, status = :status, rejection_reason = :reason,
                           published_at = :publishedAt, updated_at = :updatedAt, level = :level,
                           institution_type = :institutionType, institution = :institution,
                           discipline = :discipline, defense_year = :defenseYear, language = :language,
                           supervisor = :supervisor, research_unit = :researchUnit, doi = :doi, venue = :venue,
                           supervisor_email = :supervisorEmail, rights_confirmed_at = :rightsConfirmedAt,
                           reviewed_by = :reviewedBy, reviewed_at = :reviewedAt,
                           identity_checked = :identityChecked, proofs_checked = :proofsChecked,
                           originality_checked = :originalityChecked
                    WHERE id = :id""").params(params).update();
            if (updated == 0) throw new IllegalStateException("No depot " + id + " to update");
        }
        replaceTags(id, depot.getTagIds());
        return depot.toBuilder().id(id).build();
    }

    private void replaceTags(Long depotId, List<Long> tagIds) {
        if (tagIds.isEmpty()) {
            jdbc.sql("DELETE FROM depot_tags WHERE depot_id = :id").param("id", depotId).update();
            return;
        }
        Long[] tags = tagIds.toArray(Long[]::new);
        jdbc.sql("DELETE FROM depot_tags WHERE depot_id = :id AND tag_id <> ALL(:tags)")
                .param("id", depotId).param("tags", tags).update();
        jdbc.sql("INSERT INTO depot_tags (depot_id, tag_id) SELECT :id, t FROM unnest(:tags) AS t ON CONFLICT DO NOTHING")
                .param("id", depotId).param("tags", tags).update();
    }

    @Override
    public void delete(Long id) {
        jdbc.sql("DELETE FROM depots WHERE id = :id").param("id", id).update();
    }

    @Override
    public DepotDocument addDocument(DepotDocument document) {
        Long id = jdbc.sql("""
                INSERT INTO documents (depot_id, uploader_id, storage_key, filename, file_type, file_size, description,
                                       download_count, created_at, updated_at)
                VALUES (:depot, :uploader, :key, :filename, :type, :size, :description, 0, :createdAt, :updatedAt)
                RETURNING id""")
                .param("depot", document.getDepotId()).param("uploader", document.getUploaderId())
                .param("key", document.getStorageKey()).param("filename", document.getFilename())
                .param("type", document.getFileType()).param("size", document.getFileSize())
                .param("description", document.getDescription())
                .param("createdAt", at(document.getCreatedAt())).param("updatedAt", at(document.getUpdatedAt()))
                .query(Long.class).single();
        return document.toBuilder().id(id).build();
    }

    @Override
    public Optional<DepotDocument> findDocument(Long depotId, Long documentId) {
        return jdbc.sql("SELECT " + DOCUMENT_COLUMNS + " FROM documents WHERE id = :id AND depot_id = :depot")
                .param("id", documentId).param("depot", depotId).query(DOCUMENT_ROW).optional();
    }

    @Override
    public void removeDocument(Long documentId) {
        jdbc.sql("DELETE FROM documents WHERE id = :id").param("id", documentId).update();
    }

    @Override
    public Map<Long, Set<DepotKind>> findPublishedKinds(Collection<Long> ownerIds) {
        if (ownerIds.isEmpty()) return Map.of();
        Map<Long, Set<DepotKind>> kinds = new HashMap<>();
        jdbc.sql("SELECT DISTINCT owner_id, kind FROM depots WHERE owner_id = ANY(:owners) AND status = 'PUBLISHED'")
                .param("owners", ownerIds.toArray(Long[]::new))
                .query(row -> {
                    kinds.computeIfAbsent(row.getLong("owner_id"), owner -> EnumSet.noneOf(DepotKind.class))
                            .add(enumOf(row, "kind", DepotKind.class));
                });
        return kinds;
    }

    @Override
    public void incrementViews(Long depotId) {
        jdbc.sql("UPDATE depots SET view_count = view_count + 1 WHERE id = :id").param("id", depotId).update();
    }

    @Override
    public void incrementDownloads(Long depotId, Long documentId) {
        jdbc.sql("""
                WITH counted AS (
                    UPDATE documents SET download_count = download_count + 1
                    WHERE id = :document AND depot_id = :depot RETURNING depot_id)
                UPDATE depots SET download_count = download_count + 1 WHERE id IN (SELECT depot_id FROM counted)""")
                .param("document", documentId).param("depot", depotId).update();
    }
}
