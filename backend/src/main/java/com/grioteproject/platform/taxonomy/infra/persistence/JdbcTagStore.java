package com.grioteproject.platform.taxonomy.infra.persistence;

import com.grioteproject.platform.taxonomy.domain.model.Tag;
import com.grioteproject.platform.taxonomy.domain.port.TagStore;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;
import static com.grioteproject.platform.shared.persistence.JdbcValues.instant;
import static com.grioteproject.platform.shared.persistence.JdbcValues.longOrNull;

@Component
class JdbcTagStore implements TagStore {

    private static final String COLUMNS = "id, name, slug, proposed_by, created_at, updated_at";

    private static final RowMapper<Tag> ROW = (row, number) -> Tag.builder()
            .id(row.getLong("id"))
            .name(row.getString("name"))
            .slug(row.getString("slug"))
            .proposedBy(longOrNull(row, "proposed_by"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private final JdbcClient jdbc;

    JdbcTagStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Tag> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM tags ORDER BY name").query(ROW).list();
    }

    @Override
    public List<Tag> findAllById(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.sql("SELECT " + COLUMNS + " FROM tags WHERE id = ANY(:ids)")
                .param("ids", ids.toArray(Long[]::new)).query(ROW).list();
    }

    @Override
    public Optional<Tag> findById(Long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM tags WHERE id = :id").param("id", id).query(ROW).optional();
    }

    @Override
    public Optional<Tag> findByName(String name) {
        // Served by tags_name_lower_idx.
        return jdbc.sql("SELECT " + COLUMNS + " FROM tags WHERE lower(name) = lower(:name)")
                .param("name", name).query(ROW).optional();
    }

    @Override
    public Optional<Tag> findBySlug(String slug) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM tags WHERE slug = :slug").param("slug", slug).query(ROW).optional();
    }

    @Override
    public Tag save(Tag tag) {
        if (tag.getId() == null) {
            Long id = jdbc.sql("""
                    INSERT INTO tags (name, slug, proposed_by, created_at, updated_at)
                    VALUES (:name, :slug, :proposedBy, :createdAt, :updatedAt) RETURNING id""")
                    .param("name", tag.getName()).param("slug", tag.getSlug()).param("proposedBy", tag.getProposedBy())
                    .param("createdAt", at(tag.getCreatedAt())).param("updatedAt", at(tag.getUpdatedAt()))
                    .query(Long.class).single();
            return tag.toBuilder().id(id).build();
        }
        jdbc.sql("UPDATE tags SET name = :name, slug = :slug, proposed_by = :proposedBy, updated_at = :updatedAt WHERE id = :id")
                .param("name", tag.getName()).param("slug", tag.getSlug()).param("proposedBy", tag.getProposedBy())
                .param("updatedAt", at(tag.getUpdatedAt())).param("id", tag.getId()).update();
        return tag.toBuilder().build();
    }

    @Override
    public long countProposedSince(Long accountId, Instant since) {
        // Served by tags_proposed_by_idx.
        return jdbc.sql("SELECT count(*) FROM tags WHERE proposed_by = :account AND created_at >= :since")
                .param("account", accountId).param("since", at(since)).query(Long.class).single();
    }

    @Override
    public void delete(Long id) {
        jdbc.sql("DELETE FROM tags WHERE id = :id").param("id", id).update();
    }
}
