package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.Upload;

import java.util.List;

public interface DepotService {

    /** Creates a depot owned by this member, with its preview image and documents. */
    DepotView create(Long ownerId, DepotDraft draft, Upload cover, List<Upload> documents);

    /** Owner or admin. New documents are added to the existing ones; none is removed. */
    DepotView update(Viewer viewer, Long id, DepotChanges changes, Upload cover, List<Upload> documents);

    /** Owner or admin; the files go with the depot. */
    void delete(Viewer viewer, Long id);

    /** A depot the viewer may see, or not found. Opening a published depot counts one view. */
    DepotView read(Viewer viewer, Long id);

    /** The same, by the words of its address. */
    DepotView readBySlug(Viewer viewer, String slug);

    /** Visitors see what is published, authors their own work too, admins everything. */
    List<DepotView> list(Viewer viewer, DepotFilter filter);

    /** Removes the files of every depot an account owns, before the account and its rows go. */
    void discardOwnedBy(Long accountId);
}
