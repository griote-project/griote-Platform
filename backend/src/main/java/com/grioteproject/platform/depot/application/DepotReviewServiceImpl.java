package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AuthorRecognition;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.Verification;
import com.grioteproject.platform.depot.domain.port.DepotMetrics;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.depot.domain.port.ProofStore;
import com.grioteproject.platform.mail.domain.ChangesRequestedEmail;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.mail.domain.ReviewDecisionEmail;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Reviewed;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.function.UnaryOperator;

public class DepotReviewServiceImpl implements DepotReviewService {
    private final DepotStore depots;
    private final AccountDirectory accounts;
    private final AuthorRecognition authors;
    private final Mailer mail;
    private final Clock clock;
    private final DepotMetrics metrics;
    private final DepotLookup lookup;
    private final DepotViews views;
    private final ReviewReadiness readiness;

    public DepotReviewServiceImpl(DepotStore depots, TaxonomyService taxonomy, AccountDirectory accounts,
                                  AuthorRecognition authors, ProofStore proofs, Mailer mail, Clock clock,
                                  boolean proofsRequired, DepotMetrics metrics) {
        this.depots = depots;
        this.accounts = accounts;
        this.authors = authors;
        this.mail = mail;
        this.clock = clock;
        this.metrics = metrics;
        this.lookup = new DepotLookup(depots);
        this.views = new DepotViews(depots, taxonomy, accounts);
        this.readiness = new ReviewReadiness(accounts, proofs, proofsRequired);
    }

    @Override
    public List<String> listMissingForReview(Viewer viewer, Long id) {
        return readiness.missing(lookup.editableBy(viewer, id));
    }

    @Override
    public DepotView submit(Long requesterId, Long id, boolean rightsConfirmed) {
        Depot depot = lookup.required(id);
        DepotView moved = move(depot, review -> {
            Reviewed submitted = review.submit(depot.getOwnerId(), requesterId);
            readiness.require(depot);
            if (!rightsConfirmed) {
                throw new BadRequestException("Confirmez que vous détenez les droits sur ce travail et que vous avez l'accord "
                        + "de votre encadreur ou des autres ayants droit.");
            }
            depot.setRightsConfirmedAt(clock.instant());
            return submitted;
        });
        metrics.submitted();
        return moved;
    }

    @Override
    public DepotView approve(Long reviewerId, Long id, ReviewChecklist checks) {
        Depot depot = pendingNotOwnedBy(reviewerId, id);
        List<String> unconfirmed = (checks == null ? ReviewChecklist.none() : checks).unconfirmed(readiness.ownerVerified(depot));
        if (!unconfirmed.isEmpty()) {
            throw new BadRequestException("Confirmez toutes les vérifications avant de valider : "
                    + String.join(", ", unconfirmed) + ".");
        }
        Instant now = clock.instant();
        depot.setVerification(new Verification(reviewerId, now, checks.identityChecked(), checks.proofsChecked(),
                checks.originalityChecked()));
        DepotView moved = move(depot, review -> review.approve(now));
        metrics.approved();
        // The first accepted thesis is what turns a member into a verified author.
        authors.recognise(depot.getOwnerId());
        notifyOwner(depot, true, null);
        return moved;
    }

    @Override
    public DepotView reject(Long reviewerId, Long id, String reason) {
        Depot depot = pendingNotOwnedBy(reviewerId, id);
        if (reason == null || reason.isBlank()) throw new BadRequestException("Précisez le motif du refus.");
        depot.setVerification(new Verification(reviewerId, clock.instant(), false, false, false));
        DepotView moved = move(depot, review -> review.reject(reason));
        metrics.rejected();
        notifyOwner(depot, false, depot.getReview().rejectionReason());
        return moved;
    }

    @Override
    public DepotView requestChanges(Long reviewerId, Long id, String note) {
        Depot depot = pendingNotOwnedBy(reviewerId, id);
        DepotView moved = move(depot, review -> review.requestChanges(note));
        metrics.changesRequested();
        accounts.find(depot.getOwnerId()).ifPresent(owner -> mail.send(new ChangesRequestedEmail(owner.email(),
                owner.firstName(), depot.getTitle(), depot.getReview().rejectionReason(), "/depots/" + depot.getId())));
        return moved;
    }

    @Override
    public DepotView archive(Long id) {
        return move(lookup.required(id), Reviewed::archive);
    }

    @Override
    public DepotView unarchive(Long id) {
        return move(lookup.required(id), Reviewed::unarchive);
    }

    /** A decision is taken on a thesis waiting for review, and never by its own author. */
    private Depot pendingNotOwnedBy(Long reviewerId, Long id) {
        Depot depot = lookup.required(id);
        if (depot.getOwnerId().equals(reviewerId)) {
            throw new ForbiddenException("Vous ne pouvez pas décider du sort de votre propre mémoire.");
        }
        if (depot.getReview().status() != ReviewStatus.PENDING) {
            throw new BadRequestException("Ce mémoire n'est pas en attente de vérification.");
        }
        return depot;
    }

    private DepotView move(Depot depot, UnaryOperator<Reviewed> transition) {
        depot.setReview(transition.apply(depot.getReview()));
        depot.setUpdatedAt(Instant.now());
        return views.of(depots.save(depot));
    }

    private void notifyOwner(Depot depot, boolean approved, String reason) {
        accounts.find(depot.getOwnerId()).ifPresent(owner -> mail.send(new ReviewDecisionEmail(owner.email(),
                owner.firstName(), "dépôt", depot.getTitle(), approved, reason, "/depots/" + depot.getId())));
    }
}
