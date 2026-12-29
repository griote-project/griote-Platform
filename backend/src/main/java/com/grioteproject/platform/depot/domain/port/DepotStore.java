package com.grioteproject.platform.depot.domain.port;

import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.DepotSearch;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface DepotStore {

    /** With its tag ids and its documents. */
    Optional<Depot> findById(Long id);

    /** The same, by the words of its address. */
    Optional<Depot> findBySlug(String slug);

    /** Newest first, each with its tag ids and documents: three queries whatever the number of depots. */
    List<Depot> search(DepotSearch search);

    /** The kinds of work each of these people has online; someone with nothing published is absent. One query. */
    Map<Long, Set<DepotKind>> findPublishedKinds(Collection<Long> ownerIds);

    boolean slugTaken(String slug);

    /** Inserts a depot without an id, updates one with an id, and replaces its tags. Documents are not touched. */
    Depot save(Depot depot);

    /** Only this choice: it is no change to the work, so neither its review nor its date moves. */
    void setDownloadable(Long depotId, boolean downloadable);

    /** Removes the depot; its documents and tag links go with it. */
    void delete(Long id);

    DepotDocument addDocument(DepotDocument document);

    Optional<DepotDocument> findDocument(Long depotId, Long documentId);

    void removeDocument(Long documentId);

    /** Atomic: no read-modify-write, so two readers never lose a count. */
    void incrementViews(Long depotId);

    /** Counts one download on the document and on its depot, atomically. */
    void incrementDownloads(Long depotId, Long documentId);
}
