package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.taxonomy.domain.model.Tag;
import com.grioteproject.platform.taxonomy.domain.port.TagStore;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Keeps copies, like a database: a change that is not saved is not there when read back. */
public class InMemoryTagStore implements TagStore {

    private final Map<Long, Tag> rows = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public Tag stored(Long id) {
        return findById(id).orElseThrow();
    }

    @Override
    public List<Tag> findAll() {
        return rows.values().stream().sorted(Comparator.comparing(Tag::getName)).map(tag -> tag.toBuilder().build()).toList();
    }

    @Override
    public List<Tag> findAllById(Collection<Long> wanted) {
        return wanted.stream().filter(rows::containsKey).distinct().map(id -> rows.get(id).toBuilder().build()).toList();
    }

    @Override
    public Optional<Tag> findById(Long id) {
        return Optional.ofNullable(rows.get(id)).map(tag -> tag.toBuilder().build());
    }

    @Override
    public Optional<Tag> findByName(String name) {
        return rows.values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().map(tag -> tag.toBuilder().build());
    }

    @Override
    public Optional<Tag> findBySlug(String slug) {
        return rows.values().stream().filter(tag -> tag.getSlug().equals(slug)).findFirst().map(tag -> tag.toBuilder().build());
    }

    @Override
    public Tag save(Tag tag) {
        Tag row = tag.toBuilder().build();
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
