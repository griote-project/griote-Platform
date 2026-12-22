package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.port.CategoryStore;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Keeps copies, like a database: a change that is not saved is not there when read back. */
public class InMemoryCategoryStore implements CategoryStore {

    private final Map<Long, Category> rows = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public Category stored(Long id) {
        return findById(id).orElseThrow();
    }

    @Override
    public List<Category> findAll() {
        return rows.values().stream().sorted(Comparator.comparing(Category::getName))
                .map(category -> category.toBuilder().build()).toList();
    }

    @Override
    public List<Category> findAllById(Collection<Long> wanted) {
        return wanted.stream().filter(rows::containsKey).distinct().map(id -> rows.get(id).toBuilder().build()).toList();
    }

    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(rows.get(id)).map(category -> category.toBuilder().build());
    }

    @Override
    public Optional<Category> findByName(String name) {
        return rows.values().stream().filter(category -> category.getName().equalsIgnoreCase(name))
                .findFirst().map(category -> category.toBuilder().build());
    }

    @Override
    public Optional<Category> findBySlug(String slug) {
        return rows.values().stream().filter(category -> category.getSlug().equals(slug))
                .findFirst().map(category -> category.toBuilder().build());
    }

    @Override
    public Category save(Category category) {
        Category row = category.toBuilder().build();
        if (row.getId() == null) row.setId(ids.incrementAndGet());
        rows.put(row.getId(), row);
        return row.toBuilder().build();
    }

    @Override
    public long countProposedSince(Long accountId, java.time.Instant since) {
        return rows.values().stream().filter(row -> accountId.equals(row.getProposedBy()) && !row.getCreatedAt().isBefore(since)).count();
    }

    @Override
    public void delete(Long id) {
        rows.remove(id);
    }
}
