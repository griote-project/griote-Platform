package com.grioteproject.platform.taxonomy.infra.persistence;

import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.port.CategoryStore;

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
class JdbcCategoryStore implements CategoryStore {

    private static final String COLUMNS = "id, name, slug, description, color, proposed_by, created_at, updated_at";

    private static final RowMapper<Category> ROW = (row, number) -> Category.builder()
            .id(row.getLong("id"))
            .name(row.getString("name"))
            .slug(row.getString("slug"))
            .description(row.getString("description"))
            .color(row.getString("color"))
            .proposedBy(longOrNull(row, "proposed_by"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private final JdbcClient jdbc;

    JdbcCategoryStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Category> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM categories ORDER BY name").query(ROW).list();
    }

    @Override
    public List<Category> findAllById(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.sql("SELECT " + COLUMNS + " FROM categories WHERE id = ANY(:ids)")
                .param("ids", ids.toArray(Long[]::new)).query(ROW).list();
    }

    @Override
    public Optional<Category> findById(Long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM categories WHERE id = :id").param("id", id).query(ROW).optional();
    }

    @Override
    public Optional<Category> findByName(String name) {
        // Served by categories_name_lower_idx.
        return jdbc.sql("SELECT " + COLUMNS + " FROM categories WHERE lower(name) = lower(:name)")
                .param("name", name).query(ROW).optional();
    }

    @Override
    public Optional<Category> findBySlug(String slug) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM categories WHERE slug = :slug").param("slug", slug).query(ROW).optional();
    }

    @Override
    public Category save(Category category) {
        if (category.getId() == null) {
            Long id = jdbc.sql("""
                    INSERT INTO categories (name, slug, description, color, proposed_by, created_at, updated_at)
                    VALUES (:name, :slug, :description, :color, :proposedBy, :createdAt, :updatedAt) RETURNING id""")
                    .param("name", category.getName()).param("slug", category.getSlug())
                    .param("description", category.getDescription()).param("color", category.getColor())
                    .param("proposedBy", category.getProposedBy())
                    .param("createdAt", at(category.getCreatedAt())).param("updatedAt", at(category.getUpdatedAt()))
                    .query(Long.class).single();
            return category.toBuilder().id(id).build();
        }
        jdbc.sql("""
                UPDATE categories SET name = :name, slug = :slug, description = :description, color = :color,
                       proposed_by = :proposedBy, updated_at = :updatedAt WHERE id = :id""")
                .param("name", category.getName()).param("slug", category.getSlug())
                .param("description", category.getDescription()).param("color", category.getColor())
                .param("proposedBy", category.getProposedBy())
                .param("updatedAt", at(category.getUpdatedAt())).param("id", category.getId()).update();
        return category.toBuilder().build();
    }

    @Override
    public long countProposedSince(Long accountId, Instant since) {
        // Served by categories_proposed_by_idx.
        return jdbc.sql("SELECT count(*) FROM categories WHERE proposed_by = :account AND created_at >= :since")
                .param("account", accountId).param("since", at(since)).query(Long.class).single();
    }

    @Override
    public void delete(Long id) {
        jdbc.sql("DELETE FROM categories WHERE id = :id").param("id", id).update();
    }
}
