package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.Upload;

import java.util.List;

/** The files of a depot, one at a time. */
public interface DepotDocumentService {

    /** Owner or admin. */
    DepotDocument add(Viewer viewer, Long depotId, Upload file);

    /** The documents of a depot the viewer may see, newest first. */
    DocumentList list(Viewer viewer, Long depotId);

    /** Owner or admin; the file leaves storage too. */
    void remove(Viewer viewer, Long depotId, Long documentId);

    /**
     * A signed-in member saves the full text of a published depot, if its author allows it; its owner and the admins also read it before
     * publication. A reader's download counts on the document and the depot, the owner's own does not.
     */
    DocumentDownload download(Viewer viewer, Long depotId, Long documentId);

    /**
     * The same document for the same people, shown in the page: reading online is a view, never a download.
     * Someone who may not download it does not get the file here either: they read it through {@link DepotPages}.
     */
    DocumentDownload open(Viewer viewer, Long depotId, Long documentId);

    /**
     * What a viewer who may download the document puts in a plain link, so that the browser saves the file itself:
     * a link cannot carry an access token. Good for this document only, for two minutes.
     */
    String issueTicket(Viewer viewer, Long depotId, Long documentId);

    /** Owner or admin: whether readers may save the files. Nothing else changes, a published work stays online. */
    void allowDownloads(Viewer viewer, Long depotId, boolean allowed);

    /** A PDF of a published depot, or not found: before publication, its owner and the admins open the file itself. */
    DepotDocument requireReadable(Viewer viewer, Long depotId, Long documentId);

    /** The same download, for the holder of a ticket. */
    DocumentDownload downloadWith(String ticket, Long depotId, Long documentId);
}
