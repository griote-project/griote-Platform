package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DepotSearch;
import com.grioteproject.platform.depot.domain.model.DepotViewed;
import com.grioteproject.platform.depot.domain.model.DocumentUploaded;
import com.grioteproject.platform.depot.domain.model.SupervisorEmail;
import com.grioteproject.platform.depot.domain.port.DepotEvents;
import com.grioteproject.platform.depot.domain.port.DepotMetrics;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Reviewed;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.shared.util.Slugs;
import com.grioteproject.platform.storage.domain.CoverImages;
import com.grioteproject.platform.storage.domain.PrivateStorage;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.Upload;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class DepotServiceImpl implements DepotService {
    private final DepotStore depots;
    private final TaxonomyService taxonomy;
    private final StorageService storage;
    private final DepotEvents events;
    private final DepotMetrics metrics;
    private final DepotLookup lookup;
    private final DepotViews views;
    private final DocumentFiles files;
    private final DepotProofService proofs;

    public DepotServiceImpl(DepotStore depots, TaxonomyService taxonomy, AccountDirectory accounts, StorageService storage,
                            PrivateStorage documentStorage, DepotEvents events, DepotProofService proofs,
                            DepotMetrics metrics) {
        this.depots = depots;
        this.taxonomy = taxonomy;
        this.storage = storage;
        this.events = events;
        this.metrics = metrics;
        this.lookup = new DepotLookup(depots);
        this.views = new DepotViews(depots, taxonomy, accounts);
        this.files = new DocumentFiles(documentStorage);
        this.proofs = proofs;
    }

    @Override
    public DepotView create(Long ownerId, DepotDraft draft, Upload cover, List<Upload> documents) {
        String title = title(draft.title());
        // Review needs proofs, which can only be added to a depot that exists: it always starts as a draft.
        if (draft.status() != null && draft.status() != ReviewStatus.DRAFT) {
            throw new BadRequestException("Un mémoire commence comme brouillon : ajoutez vos pièces justificatives, "
                    + "puis envoyez-le pour vérification.");
        }
        checkClassification(draft.categoryId(), draft.tagIds());
        List<Upload> uploads = files.checked(documents);
        String coverImage = CoverImages.resolveOptional(storage, cover, null, null);

        List<DepotDocument> stored = new ArrayList<>();
        try {
            Depot depot = depots.save(Depot.builder().ownerId(ownerId).categoryId(draft.categoryId()).title(title)
                    .kind(draft.kind()).slug(Slugs.uniqueFrom(title, depots::slugTaken)).description(blankToNull(draft.description()))
                    .coverImage(coverImage).details(draft.details()).supervisorEmail(draft.supervisorEmail()).review(Reviewed.draft())
                    .tagIds(distinct(draft.tagIds())).build());
            for (Upload upload : uploads) stored.add(depots.addDocument(files.store(depot.getId(), ownerId, upload)));
            stored.forEach(document -> {
                events.uploaded(new DocumentUploaded(depot.getId(), document.getId(), ownerId));
                metrics.documentUploaded();
            });
            return views.of(lookup.required(depot.getId()));
        } catch (RuntimeException failed) {
            // The database rolls back; the files already in storage would be orphans, so they go too.
            files.discard(stored);
            CoverImages.discard(storage, coverImage);
            throw failed;
        }
    }

    @Override
    public DepotView update(Viewer viewer, Long id, DepotChanges changes, Upload cover, List<Upload> documents) {
        Depot depot = lookup.changeableBy(viewer, id);
        if (changes.title() != null) depot.setTitle(title(changes.title()));
        if (changes.description() != null) depot.setDescription(blankToNull(changes.description()));
        if (changes.categoryId() != null || changes.tagIds() != null) {
            checkClassification(changes.categoryId(), changes.tagIds());
        }
        if (changes.categoryId() != null) depot.setCategoryId(changes.categoryId());
        if (changes.tagIds() != null) depot.setTagIds(distinct(changes.tagIds()));
        depot.setDetails(depot.getDetails().overriddenBy(changes.details()));
        if (changes.supervisorEmail() != null) depot.setSupervisorEmail(SupervisorEmail.clean(changes.supervisorEmail()));
        List<Upload> uploads = files.checked(documents);
        String previous = depot.getCoverImage();
        String coverImage = CoverImages.resolveOptional(storage, cover, null, previous);
        depot.setCoverImage(coverImage);
        depot.setUpdatedAt(Instant.now());

        List<DepotDocument> stored = new ArrayList<>();
        try {
            depots.save(depot);
            for (Upload upload : uploads) stored.add(depots.addDocument(files.store(id, viewer.accountId(), upload)));
            stored.forEach(document -> {
                events.uploaded(new DocumentUploaded(id, document.getId(), viewer.accountId()));
                metrics.documentUploaded();
            });
        } catch (RuntimeException failed) {
            files.discard(stored);
            if (coverImage != null && !coverImage.equals(previous)) CoverImages.discard(storage, coverImage);
            throw failed;
        }
        if (previous != null && !previous.equals(coverImage)) CoverImages.discard(storage, previous);
        return views.of(lookup.required(id));
    }

    @Override
    public void delete(Viewer viewer, Long id) {
        Depot depot = lookup.editableBy(viewer, id);
        proofs.discardAll(id);
        depots.delete(id);
        files.discard(depot.getDocuments());
        CoverImages.discard(storage, depot.getCoverImage());
    }

    @Override
    public DepotView read(Viewer viewer, Long id) {
        return opened(viewer, lookup.visibleTo(viewer, id));
    }

    @Override
    public DepotView readBySlug(Viewer viewer, String slug) {
        return opened(viewer, lookup.visibleTo(viewer, slug));
    }

    private DepotView opened(Viewer viewer, Depot depot) {
        if (depot.isPublished() && !viewer.isOwner(depot.getOwnerId())) {
            depots.incrementViews(depot.getId());
            depot.setViewCount(depot.getViewCount() + 1);
            events.viewed(new DepotViewed(depot.getId(), viewer.accountId()));
        }
        return views.of(depot);
    }

    @Override
    public List<DepotView> list(Viewer viewer, DepotFilter filter) {
        return views.ofAll(depots.search(new DepotSearch(filter.ownerId(), filter.categoryId(), filter.status(),
                filter.level(), viewer.admin(), viewer.accountId(), filter.kind())));
    }

    @Override
    public void discardOwnedBy(Long accountId) {
        for (Depot depot : depots.search(new DepotSearch(accountId, null, null, null, true, accountId))) {
            proofs.discardAll(depot.getId());
            files.discard(depot.getDocuments());
            CoverImages.discard(storage, depot.getCoverImage());
        }
    }

    private void checkClassification(Long categoryId, List<Long> tagIds) {
        if (categoryId != null) taxonomy.requireCategory(categoryId);
        taxonomy.requireTags(tagIds);
    }

    private static List<Long> distinct(List<Long> ids) {
        return ids == null ? new ArrayList<>() : new ArrayList<>(ids.stream().distinct().toList());
    }

    private static String title(String value) {
        if (value == null || value.isBlank()) throw new BadRequestException("Le titre est obligatoire.");
        String clean = value.strip();
        if (clean.length() > 255) throw new BadRequestException("Le titre ne doit pas dépasser 255 caractères.");
        return clean;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
