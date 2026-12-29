package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.PageSheet;
import com.grioteproject.platform.depot.domain.port.PageRenderer;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.exception.UnauthenticatedException;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.PrivateStorage;

import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

public class DepotPagesImpl implements DepotPages {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DepotDocumentService documents;
    private final PrivateStorage storage;
    private final AccountDirectory accounts;
    private final PageRenderer renderer;
    private final Clock clock;

    public DepotPagesImpl(DepotDocumentService documents, PrivateStorage storage, AccountDirectory accounts,
                          PageRenderer renderer, Clock clock) {
        this.documents = documents;
        this.storage = storage;
        this.accounts = accounts;
        this.renderer = renderer;
        this.clock = clock;
    }

    @Override
    public PageSheet describe(Viewer viewer, Long depotId, Long documentId) {
        DepotDocument document = documents.requireReadable(viewer, depotId, documentId);
        return renderer.measure(document.getStorageKey(), bytes(document));
    }

    @Override
    public byte[] draw(Viewer viewer, Long depotId, Long documentId, int page) {
        DepotDocument document = documents.requireReadable(viewer, depotId, documentId);
        AccountSummary reader = accounts.find(viewer.accountId())
                .orElseThrow(() -> new UnauthenticatedException("Reconnectez-vous pour lire ce document."));
        // The number finds the account behind a copy even when two members share a name; an address would expose it.
        String mark = (reader.firstName() + " " + reader.lastName()).strip() + " · membre " + reader.id() + " · " + DAY.format(LocalDate.now(clock));
        return renderer.draw(document.getStorageKey(), bytes(document), page, mark);
    }

    private Supplier<InputStream> bytes(DepotDocument document) {
        return () -> storage.read(document.getStorageKey())
                .orElseThrow(() -> new NotFoundException("Ce document est introuvable.")).content();
    }
}
