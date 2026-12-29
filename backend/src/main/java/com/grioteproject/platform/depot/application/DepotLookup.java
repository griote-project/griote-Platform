package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Viewer;

/** Loading a depot for someone, with the rule that decides whether they may: written once for the three services. */
final class DepotLookup {

    private final DepotStore depots;

    DepotLookup(DepotStore depots) {
        this.depots = depots;
    }

    Depot required(Long id) {
        return depots.findById(id).orElseThrow(() -> new NotFoundException("Dépôt", "id", id));
    }

    Depot visibleTo(Viewer viewer, String slug) {
        return depots.findBySlug(slug).filter(depot -> viewer.canSee(depot.getOwnerId(), depot.getReview()))
                .orElseThrow(() -> new NotFoundException("Dépôt", "adresse", slug));
    }

    /** What an outsider may not see does not exist for them: not found, never forbidden. */
    Depot visibleTo(Viewer viewer, Long id) {
        Depot depot = required(id);
        if (!viewer.canSee(depot.getOwnerId(), depot.getReview())) throw new NotFoundException("Dépôt", "id", id);
        return depot;
    }

    Depot editableBy(Viewer viewer, Long id) {
        Depot depot = visibleTo(viewer, id);
        if (!viewer.canEdit(depot.getOwnerId())) throw new ForbiddenException("Vous ne pouvez pas modifier ce dépôt.");
        return depot;
    }

    /**
     * For a change to what the depot contains. An admin may always correct it. Its author may while it is
     * theirs to finish; not while it is under review or archived; and changing a published one makes it
     * a draft again, to be sent back to review, so what readers see was always seen by the team. The caller saves the depot.
     */
    Depot changeableBy(Viewer viewer, Long id) {
        Depot depot = editableBy(viewer, id);
        if (viewer.admin()) return depot;
        ReviewStatus status = depot.getReview().status();
        if (status == ReviewStatus.PENDING) {
            throw new BadRequestException("Ce mémoire est en cours de vérification : attendez la décision de l'équipe avant de le modifier.");
        }
        if (status == ReviewStatus.ARCHIVED) {
            throw new BadRequestException("Ce mémoire est archivé : contactez l'équipe pour le modifier.");
        }
        if (status == ReviewStatus.PUBLISHED) depot.setReview(depot.getReview().reopen());
        return depot;
    }
}
