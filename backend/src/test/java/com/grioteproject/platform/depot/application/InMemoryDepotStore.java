package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.DepotSearch;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.shared.publication.ReviewStatus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A DepotStore that keeps copies, like a database: an aggregate changed and not saved is
 * unchanged when read back. Counters live beside the copy, as in SQL they are never written by a save.
 */
public class InMemoryDepotStore implements DepotStore {

    private final Map<Long, Depot> depots = new LinkedHashMap<>();
    private final Map<Long, DepotDocument> documents = new LinkedHashMap<>();
    private final Map<Long, Long> views = new LinkedHashMap<>();
    private final Map<Long, Long> downloads = new LinkedHashMap<>();
    private final AtomicLong depotIds = new AtomicLong();
    private final AtomicLong documentIds = new AtomicLong();

    public Depot stored(Long id) {
        return findById(id).orElseThrow();
    }

    public boolean contains(Long id) {
        return depots.containsKey(id);
    }

    public int documentCount() {
        return documents.size();
    }

    @Override
    public Optional<Depot> findById(Long id) {
        return Optional.ofNullable(depots.get(id)).map(this::copy);
    }

    @Override
    public Optional<Depot> findBySlug(String slug) {
        return depots.values().stream().filter(depot -> slug.equals(depot.getSlug())).findFirst().map(this::copy);
    }

    @Override
    public void setDownloadable(Long depotId, boolean downloadable) {
        depots.get(depotId).setDownloadable(downloadable);
    }

    @Override
    public List<Depot> search(DepotSearch search) {
        return depots.values().stream()
                .filter(depot -> search.everything() || depot.getReview().status() == ReviewStatus.PUBLISHED
                        || depot.getOwnerId().equals(search.visibleTo()))
                .filter(depot -> search.ownerId() == null || depot.getOwnerId().equals(search.ownerId()))
                .filter(depot -> search.categoryId() == null || search.categoryId().equals(depot.getCategoryId()))
                .filter(depot -> search.level() == null || search.level() == depot.getDetails().level())
                .filter(depot -> search.status() == null || depot.getReview().status() == search.status())
                .sorted(Comparator.comparing(Depot::getId).reversed())
                .map(this::copy).toList();
    }

    @Override
    public Map<Long, Set<DepotKind>> findPublishedKinds(Collection<Long> ownerIds) {
        Map<Long, Set<DepotKind>> kinds = new LinkedHashMap<>();
        depots.values().stream()
                .filter(depot -> ownerIds.contains(depot.getOwnerId()) && depot.getReview().status() == ReviewStatus.PUBLISHED)
                .forEach(depot -> kinds.computeIfAbsent(depot.getOwnerId(), owner -> EnumSet.noneOf(DepotKind.class)).add(depot.getKind()));
        return kinds;
    }

    @Override
    public boolean slugTaken(String slug) {
        return depots.values().stream().anyMatch(depot -> depot.getSlug().equals(slug));
    }

    @Override
    public Depot save(Depot depot) {
        Depot row = depot.toBuilder().documents(new ArrayList<>()).tagIds(new ArrayList<>(depot.getTagIds())).build();
        if (row.getId() == null) row.setId(depotIds.incrementAndGet());
        else {
            // Neither is written by an update, as in the database.
            row.setSlug(depots.get(row.getId()).getSlug());
            row.setDownloadable(depots.get(row.getId()).isDownloadable());
        }
        depots.put(row.getId(), row);
        return copy(row);
    }

    @Override
    public void delete(Long id) {
        depots.remove(id);
        documents.values().removeIf(document -> document.getDepotId().equals(id));
    }

    @Override
    public DepotDocument addDocument(DepotDocument document) {
        DepotDocument row = document.toBuilder().build();
        row.setId(documentIds.incrementAndGet());
        documents.put(row.getId(), row);
        return row.toBuilder().build();
    }

    @Override
    public Optional<DepotDocument> findDocument(Long depotId, Long documentId) {
        return Optional.ofNullable(documents.get(documentId)).filter(document -> document.getDepotId().equals(depotId))
                .map(document -> document.toBuilder().build());
    }

    @Override
    public void removeDocument(Long documentId) {
        documents.remove(documentId);
    }

    @Override
    public void incrementViews(Long depotId) {
        views.merge(depotId, 1L, Long::sum);
    }

    @Override
    public void incrementDownloads(Long depotId, Long documentId) {
        downloads.merge(depotId, 1L, Long::sum);
        documents.get(documentId).setDownloadCount(documents.get(documentId).getDownloadCount() + 1);
    }

    public long views(Long depotId) {
        return views.getOrDefault(depotId, 0L);
    }

    public long downloads(Long depotId) {
        return downloads.getOrDefault(depotId, 0L);
    }

    private Depot copy(Depot depot) {
        List<DepotDocument> children = documents.values().stream().filter(document -> document.getDepotId().equals(depot.getId()))
                .sorted(Comparator.comparing(DepotDocument::getId).reversed()).map(document -> document.toBuilder().build()).toList();
        return depot.toBuilder().tagIds(new ArrayList<>(depot.getTagIds())).documents(new ArrayList<>(children))
                .viewCount(views(depot.getId())).downloadCount(downloads(depot.getId())).build();
    }
}
