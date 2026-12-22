package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.ProofRequirements;
import com.grioteproject.platform.depot.domain.port.ProofStore;
import com.grioteproject.platform.shared.exception.BadRequestException;

import java.util.ArrayList;
import java.util.List;

/**
 * What a depot still needs before a review: its own fields, then the proofs its depositor owes, when the
 * platform asks for them at all ({@code app.proofs.required}).
 */
final class ReviewReadiness {

    private final AccountDirectory accounts;
    private final ProofStore proofs;
    private final boolean proofsRequired;

    ReviewReadiness(AccountDirectory accounts, ProofStore proofs, boolean proofsRequired) {
        this.accounts = accounts;
        this.proofs = proofs;
        this.proofsRequired = proofsRequired;
    }

    /** An author or an admin: someone whose identity and studies were established once already. */
    boolean ownerVerified(Depot depot) {
        return accounts.find(depot.getOwnerId()).map(owner -> owner.role() != Role.USER).orElse(false);
    }

    List<String> missing(Depot depot) {
        List<String> missing = new ArrayList<>(depot.missingForReview());
        if (proofsRequired && depot.getKind() == DepotKind.THESIS) missing.addAll(ProofRequirements.missing(ownerVerified(depot), proofs.findByDepot(depot.getId())));
        return missing;
    }

    void require(Depot depot) {
        List<String> missing = missing(depot);
        if (!missing.isEmpty()) {
            throw new BadRequestException("Pour soumettre ce mémoire, il manque : " + String.join(", ", missing) + ".");
        }
    }
}
