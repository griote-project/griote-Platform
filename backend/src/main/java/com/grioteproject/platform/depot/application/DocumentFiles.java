package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DocumentTypes;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.storage.domain.PrivateStorage;
import com.grioteproject.platform.storage.domain.Upload;

import java.util.List;
import java.util.Objects;

/**
 * Checking uploads before anything is stored, and turning them into documents once they are. The
 * files go to the private bucket: the full text of a thesis is read through the download route,
 * by members who are signed in, never by a link that anyone could pass around.
 */
final class DocumentFiles {

    private final PrivateStorage storage;

    DocumentFiles(PrivateStorage storage) {
        this.storage = storage;
    }

    /** Drops the empty parts of a form and refuses a type the platform does not accept, before storing anything. */
    List<Upload> checked(List<Upload> uploads) {
        if (uploads == null) return List.of();
        List<Upload> files = uploads.stream().filter(Objects::nonNull).filter(upload -> !upload.isEmpty())
                .map(Upload::withDetectedType).toList();
        for (Upload file : files) {
            if (!DocumentTypes.accepts(file.contentType())) {
                throw new BadRequestException("Ce type de fichier n'est pas accepté. Envoyez votre texte au format PDF.");
            }
        }
        return files;
    }

    DepotDocument store(Long depotId, Long uploaderId, Upload file) {
        String name = file.originalName() == null || file.originalName().isBlank() ? "document" : file.originalName().strip();
        String key = storage.store(name, file.content(), file.contentType());
        return DepotDocument.builder().depotId(depotId).uploaderId(uploaderId).storageKey(key).filename(name)
                .fileType(file.contentType()).fileSize((long) file.content().length).build();
    }

    void discard(Iterable<DepotDocument> documents) {
        documents.forEach(document -> storage.delete(document.getStorageKey()));
    }
}
