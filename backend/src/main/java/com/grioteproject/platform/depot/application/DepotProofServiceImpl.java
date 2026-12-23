package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotProof;
import com.grioteproject.platform.depot.domain.model.ProofKind;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.depot.domain.port.ProofStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.PrivateStorage;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.Upload;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;

public class DepotProofServiceImpl implements DepotProofService {

    private static final Logger log = LoggerFactory.getLogger(DepotProofServiceImpl.class);

    static final int MAX_PROOFS = 10;
    static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final Set<String> TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    private final DepotStore depots;
    private final ProofStore proofs;
    private final PrivateStorage storage;
    private final DepotLookup lookup;

    public DepotProofServiceImpl(DepotStore depots, ProofStore proofs, PrivateStorage storage) {
        this.depots = depots;
        this.proofs = proofs;
        this.storage = storage;
        this.lookup = new DepotLookup(depots);
    }

    @Override
    public DepotProof add(Viewer viewer, Long depotId, ProofKind kind, Upload sent, boolean consent) {
        Depot depot = ownedAndOpen(viewer, depotId);
        Upload file = sent == null ? null : sent.withDetectedType();
        if (kind == null) throw new BadRequestException("Précisez de quel justificatif il s'agit.");
        if (!consent) {
            throw new BadRequestException("Vous devez accepter que vos pièces justificatives soient traitées "
                    + "pour vérification, puis supprimées après la décision.");
        }
        check(file);
        if (proofs.findByDepot(depotId).size() >= MAX_PROOFS) {
            throw new BadRequestException("Vous ne pouvez pas joindre plus de " + MAX_PROOFS + " justificatifs.");
        }
        String name = file.originalName() == null || file.originalName().isBlank() ? "justificatif" : file.originalName().strip();
        String key = storage.store(name, file.content(), file.contentType());
        try {
            return proofs.add(DepotProof.builder().depotId(depot.getId()).kind(kind).storageKey(key).filename(name)
                    .fileType(file.contentType()).fileSize((long) file.content().length).build());
        } catch (RuntimeException failed) {
            storage.delete(key);
            throw failed;
        }
    }

    @Override
    public List<DepotProof> list(Viewer viewer, Long depotId) {
        ownerOrAdmin(viewer, depotId);
        return proofs.findByDepot(depotId);
    }

    @Override
    public void remove(Viewer viewer, Long depotId, Long proofId) {
        ownedAndOpen(viewer, depotId);
        DepotProof proof = proofs.find(depotId, proofId).orElseThrow(() -> new NotFoundException("Justificatif", "id", proofId));
        proofs.remove(proofId);
        storage.delete(proof.getStorageKey());
    }

    @Override
    public ProofDownload requireDownload(Viewer viewer, Long depotId, Long proofId) {
        ownerOrAdmin(viewer, depotId);
        DepotProof proof = proofs.find(depotId, proofId).orElseThrow(() -> new NotFoundException("Justificatif", "id", proofId));
        StorageService.StoredObject stored = storage.read(proof.getStorageKey())
                .orElseThrow(() -> new NotFoundException("Justificatif", "id", proofId));
        // Who opened which proof is the one trace a sensitive file must leave; the content never is logged.
        log.info("Account {} opened proof {} of depot {}", viewer.accountId(), proofId, depotId);
        return new ProofDownload(proof.getFilename(), stored.contentType() != null ? stored.contentType() : proof.getFileType(),
                stored.size(), stored.content());
    }

    @Override
    public void discardAll(Long depotId) {
        for (DepotProof proof : proofs.findByDepot(depotId)) {
            proofs.remove(proof.getId());
            storage.delete(proof.getStorageKey());
        }
    }

    /** What a stranger may not see does not exist for them: not found, never forbidden. */
    private Depot ownerOrAdmin(Viewer viewer, Long depotId) {
        Depot depot = lookup.required(depotId);
        if (!viewer.canEdit(depot.getOwnerId())) throw new NotFoundException("Dépôt", "id", depotId);
        return depot;
    }

    private Depot ownedAndOpen(Viewer viewer, Long depotId) {
        Depot depot = ownerOrAdmin(viewer, depotId);
        if (!viewer.isOwner(depot.getOwnerId())) throw new ForbiddenException("Seul l'auteur peut joindre ou retirer ses justificatifs.");
        if (!depot.getReview().awaitsAuthor()) {
            throw new BadRequestException("Les justificatifs ne peuvent plus être modifiés : ce mémoire est en cours de vérification ou publié.");
        }
        return depot;
    }

    private static void check(Upload file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Aucun fichier n'a été envoyé.");
        if (file.contentType() == null || !TYPES.contains(file.contentType().toLowerCase())) {
            throw new BadRequestException("Un justificatif est un PDF, une image JPEG ou une image PNG.");
        }
        if (file.content().length > MAX_BYTES) {
            throw new BadRequestException("Un justificatif ne doit pas dépasser 10 Mo.");
        }
    }
}
