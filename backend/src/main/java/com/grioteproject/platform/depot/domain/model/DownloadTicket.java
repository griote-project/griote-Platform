package com.grioteproject.platform.depot.domain.model;

import java.time.Instant;

/** The right of one person to download one document, for a moment. */
public record DownloadTicket(Long accountId, boolean admin, Long depotId, Long documentId, Instant expiresAt) {

    public boolean opens(Long depot, Long document, Instant now) {
        return depotId.equals(depot) && documentId.equals(document) && now.isBefore(expiresAt);
    }
}
