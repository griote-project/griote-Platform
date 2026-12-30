package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DocumentDownloaded;
import com.grioteproject.platform.depot.domain.model.DocumentUploaded;
import com.grioteproject.platform.depot.domain.model.DownloadTicket;
import com.grioteproject.platform.depot.domain.port.DepotEvents;
import com.grioteproject.platform.depot.domain.port.DepotMetrics;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.depot.domain.port.DownloadTickets;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.PrivateStorage;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.Upload;

import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;

public class DepotDocumentServiceImpl implements DepotDocumentService {
    static final Duration TICKET_LIFE = Duration.ofMinutes(2);

    private final DepotStore depots;
    private final PrivateStorage storage;
    private final DepotEvents events;
    private final DepotMetrics metrics;
    private final DepotLookup lookup;
    private final DocumentFiles files;
    private final DownloadTickets tickets;
    private final Clock clock;

    public DepotDocumentServiceImpl(DepotStore depots, PrivateStorage storage, DepotEvents events,
                                    DownloadTickets tickets, Clock clock, DepotMetrics metrics) {
        this.depots = depots;
        this.storage = storage;
        this.events = events;
        this.metrics = metrics;
        this.lookup = new DepotLookup(depots);
        this.files = new DocumentFiles(storage);
        this.tickets = tickets;
        this.clock = clock;
    }

    @Override
    public DepotDocument add(Viewer viewer, Long depotId, Upload file) {
        Depot depot = lookup.changeableBy(viewer, depotId);
        List<Upload> checked = files.checked(file == null ? List.of() : List.of(file));
        if (checked.isEmpty()) throw new BadRequestException("Aucun fichier n'a été envoyé.");
        DepotDocument stored = files.store(depotId, viewer.accountId(), checked.get(0));
        try {
            DepotDocument saved = depots.addDocument(stored);
            depots.save(depot);
            events.uploaded(new DocumentUploaded(depotId, saved.getId(), viewer.accountId()));
            metrics.documentUploaded();
            return saved;
        } catch (RuntimeException failed) {
            files.discard(List.of(stored));
            throw failed;
        }
    }

    @Override
    public DocumentList list(Viewer viewer, Long depotId) {
        Depot depot = lookup.visibleTo(viewer, depotId);
        return new DocumentList(depot.isPublished(), depot.getDocuments().stream()
                .sorted(Comparator.comparing(DepotDocument::getCreatedAt).thenComparing(DepotDocument::getId).reversed())
                .toList());
    }

    @Override
    public void remove(Viewer viewer, Long depotId, Long documentId) {
        Depot depot = lookup.changeableBy(viewer, depotId);
        DepotDocument document = document(depotId, documentId);
        depots.removeDocument(documentId);
        depots.save(depot);
        files.discard(List.of(document));
    }

    @Override
    public DocumentDownload download(Viewer viewer, Long depotId, Long documentId) {
        Depot depot = lookup.visibleTo(viewer, depotId);
        DocumentDownload file = open(viewer, depotId, documentId);
        if (depot.isPublished() && !viewer.isOwner(depot.getOwnerId())) {
            depots.incrementDownloads(depotId, documentId);
            events.downloaded(new DocumentDownloaded(depotId, documentId));
            metrics.documentDownloaded();
        }
        return file;
    }

    @Override
    public DocumentDownload open(Viewer viewer, Long depotId, Long documentId) {
        // Not found rather than forbidden: what the viewer may not see does not exist for them.
        requireDownloadable(viewer, lookup.visibleTo(viewer, depotId));
        DepotDocument document = document(depotId, documentId);
        StorageService.StoredObject stored = storage.read(document.getStorageKey())
                .orElseThrow(() -> new NotFoundException("Fichier", "clé", document.getStorageKey()));
        return new DocumentDownload(document.getFilename(),
                stored.contentType() != null ? stored.contentType() : document.getFileType(), stored.size(), stored.content());
    }

    @Override
    public String issueTicket(Viewer viewer, Long depotId, Long documentId) {
        requireDownloadable(viewer, lookup.visibleTo(viewer, depotId));
        document(depotId, documentId);
        return tickets.write(new DownloadTicket(viewer.accountId(), viewer.admin(), depotId, documentId,
                clock.instant().plus(TICKET_LIFE)));
    }

    @Override
    public DocumentDownload downloadWith(String ticket, Long depotId, Long documentId) {
        DownloadTicket valid = tickets.read(ticket).filter(read -> read.opens(depotId, documentId, clock.instant()))
                .orElseThrow(() -> new ForbiddenException("Ce lien de téléchargement a expiré : revenez sur la page et recommencez."));
        return download(new Viewer(valid.accountId(), valid.admin()), depotId, documentId);
    }

    @Override
    public void allowDownloads(Viewer viewer, Long depotId, boolean allowed) {
        lookup.editableBy(viewer, depotId);
        depots.setDownloadable(depotId, allowed);
    }

    @Override
    public DepotDocument requireReadable(Viewer viewer, Long depotId, Long documentId) {
        Depot depot = lookup.visibleTo(viewer, depotId);
        DepotDocument document = document(depotId, documentId);
        if (!depot.isPublished() || !"pdf".equals(document.fileExtension())) throw new NotFoundException("Document", "id", documentId);
        return document;
    }

    private static void requireDownloadable(Viewer viewer, Depot depot) {
        if (!depot.isDownloadable() && !viewer.canEdit(depot.getOwnerId())) {
            throw new ForbiddenException("L'auteur n'autorise pas le téléchargement : lisez ce travail en ligne ou écrivez-lui.");
        }
    }

    private DepotDocument document(Long depotId, Long documentId) {
        return depots.findDocument(depotId, documentId)
                .orElseThrow(() -> new NotFoundException("Document", "id", documentId));
    }
}
