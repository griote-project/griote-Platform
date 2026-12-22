package com.grioteproject.platform.taxonomy.infra.persistence;

import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;
import com.grioteproject.platform.taxonomy.domain.port.InstitutionStore;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;
import static com.grioteproject.platform.shared.persistence.JdbcValues.instant;
import static com.grioteproject.platform.shared.persistence.JdbcValues.longOrNull;

@Component
class JdbcInstitutionStore implements InstitutionStore {

    private static final String COLUMNS = "id, name, acronym, slug, kind, proposed_by, created_at, updated_at";

    private static final RowMapper<Institution> ROW = (row, number) -> Institution.builder()
            .id(row.getLong("id"))
            .name(row.getString("name"))
            .acronym(row.getString("acronym"))
            .slug(row.getString("slug"))
            .kind(InstitutionKind.valueOf(row.getString("kind")))
            .proposedBy(longOrNull(row, "proposed_by"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private final JdbcClient jdbc;

    JdbcInstitutionStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Institution> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM institutions ORDER BY name").query(ROW).list();
    }

    @Override
    public Optional<Institution> findById(Long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM institutions WHERE id = :id").param("id", id).query(ROW).optional();
    }

    @Override
    public Optional<Institution> findByName(String name) {
        // Served by institutions_name_lower_idx.
        return jdbc.sql("SELECT " + COLUMNS + " FROM institutions WHERE lower(name) = lower(:name)")
                .param("name", name).query(ROW).optional();
    }

    @Override
    public Optional<Institution> findBySlug(String slug) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM institutions WHERE slug = :slug").param("slug", slug).query(ROW).optional();
    }

    @Override
    public Institution save(Institution institution) {
        if (institution.getId() == null) {
            Long id = jdbc.sql("""
                    INSERT INTO institutions (name, acronym, slug, kind, proposed_by, created_at, updated_at)
                    VALUES (:name, :acronym, :slug, :kind, :proposedBy, :createdAt, :updatedAt) RETURNING id""")
                    .param("name", institution.getName()).param("acronym", institution.getAcronym())
                    .param("slug", institution.getSlug()).param("kind", institution.getKind().name())
                    .param("proposedBy", institution.getProposedBy())
                    .param("createdAt", at(institution.getCreatedAt())).param("updatedAt", at(institution.getUpdatedAt()))
                    .query(Long.class).single();
            return institution.toBuilder().id(id).build();
        }
        jdbc.sql("""
                UPDATE institutions SET name = :name, acronym = :acronym, slug = :slug, kind = :kind,
                       proposed_by = :proposedBy, updated_at = :updatedAt WHERE id = :id""")
                .param("name", institution.getName()).param("acronym", institution.getAcronym())
                .param("slug", institution.getSlug()).param("kind", institution.getKind().name())
                .param("proposedBy", institution.getProposedBy())
                .param("updatedAt", at(institution.getUpdatedAt())).param("id", institution.getId()).update();
        return institution.toBuilder().build();
    }

    @Override
    public void delete(Long id) {
        jdbc.sql("DELETE FROM institutions WHERE id = :id").param("id", id).update();
    }

    @Override
    public long countProposedSince(Long accountId, Instant since) {
        // Served by institutions_proposed_by_idx.
        return jdbc.sql("SELECT count(*) FROM institutions WHERE proposed_by = :account AND created_at >= :since")
                .param("account", accountId).param("since", at(since)).query(Long.class).single();
    }
}
