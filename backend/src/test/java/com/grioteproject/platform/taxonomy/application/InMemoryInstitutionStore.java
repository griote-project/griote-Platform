package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.port.InstitutionStore;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Keeps copies, like a database: a change that is not saved is not there when read back. */
public class InMemoryInstitutionStore implements InstitutionStore {

    private final Map<Long, Institution> rows = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public Institution stored(Long id) {
        return findById(id).orElseThrow();
    }

    @Override
    public List<Institution> findAll() {
        return rows.values().stream().sorted(Comparator.comparing(Institution::getName)).map(row -> row.toBuilder().build()).toList();
    }

    @Override
    public Optional<Institution> findById(Long id) {
        return Optional.ofNullable(rows.get(id)).map(row -> row.toBuilder().build());
    }

    @Override
    public Optional<Institution> findByName(String name) {
        return rows.values().stream().filter(row -> row.getName().equalsIgnoreCase(name)).findFirst().map(row -> row.toBuilder().build());
    }

    @Override
    public Optional<Institution> findBySlug(String slug) {
        return rows.values().stream().filter(row -> row.getSlug().equals(slug)).findFirst().map(row -> row.toBuilder().build());
    }

    @Override
    public Institution save(Institution institution) {
        Institution row = institution.toBuilder().build();
        if (row.getId() == null) row.setId(ids.incrementAndGet());
        rows.put(row.getId(), row);
        return row.toBuilder().build();
    }

    @Override
    public void delete(Long id) {
        rows.remove(id);
    }

    @Override
    public long countProposedSince(Long accountId, Instant since) {
        return rows.values().stream().filter(row -> accountId.equals(row.getProposedBy()) && !row.getCreatedAt().isBefore(since)).count();
    }
}
