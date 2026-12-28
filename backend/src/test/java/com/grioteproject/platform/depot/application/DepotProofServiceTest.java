package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotProof;
import com.grioteproject.platform.depot.domain.model.ProofKind;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.storage.domain.Upload;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DepotProofServiceTest {

    private final DepotFixture f = new DepotFixture();

    private Long draft() {
        return f.draft(f.owner, "Mon mémoire").depot().getId();
    }

    private static Upload file(String name, String type) {
        return new Upload(name, type, new byte[]{1, 2, 3});
    }

    @Test
    @DisplayName("a PDF proof sent with a generic type, as phones do, is accepted and kept as a PDF")
    void acceptsAPdfProofWhateverItsDeclaredType() {
        Long id = draft();
        byte[] pdf = "%PDF-1.4\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

        DepotProof proof = f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK, new Upload("pv.pdf", "application/octet-stream", pdf), true);

        assertThat(proof.getFileType()).isEqualTo("application/pdf");
    }

    @Test
    @DisplayName("the owner adds a proof: the file goes to the private storage, never the public one, and the row keeps its kind")
    void addsAProof() {
        Long id = draft();

        DepotProof proof = f.proofService.add(f.viewer(f.owner), id, ProofKind.IDENTITY, file("cni.pdf", "application/pdf"), true);

        assertThat(proof.getKind()).isEqualTo(ProofKind.IDENTITY);
        assertThat(proof.getFilename()).isEqualTo("cni.pdf");
        assertThat(proof.getFileSize()).isEqualTo(3);
        assertThat(f.privateStorage.has(proof.getStorageKey())).isTrue();
        assertThat(f.storage.count()).isZero();
        assertThat(f.proofs.findByDepot(id)).hasSize(1);
    }

    @Test
    @DisplayName("without the consent of the owner nothing is stored")
    void consentIsRequired() {
        Long id = draft();

        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, ProofKind.IDENTITY, file("cni.pdf", "application/pdf"), false))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("accepter");

        assertThat(f.privateStorage.count()).isZero();
        assertThat(f.proofs.count()).isZero();
    }

    @Test
    @DisplayName("only a PDF, a JPEG or a PNG under 10 MB is accepted, and the kind must be given")
    void checksTheFile() {
        Long id = draft();

        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK, file("a.exe", "application/x-msdownload"), true))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK, null, true))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK,
                new Upload("gros.pdf", "application/pdf", new byte[DepotProofServiceImpl.MAX_BYTES + 1]), true))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("10 Mo");
        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, null, file("a.pdf", "application/pdf"), true))
                .isInstanceOf(BadRequestException.class);

        assertThat(f.privateStorage.count()).isZero();
    }

    @Test
    @DisplayName("a depot takes no more than ten proofs")
    void limitsTheCount() {
        Long id = draft();
        for (int i = 0; i < DepotProofServiceImpl.MAX_PROOFS; i++) {
            f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK, file("p" + i + ".pdf", "application/pdf"), true);
        }

        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK, file("de-trop.pdf", "application/pdf"), true))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("proofs can only be changed while the author has the move: not once the depot is waiting for review or published")
    void lockedOnceSubmitted() {
        Long id = f.ready(f.owner, "Prêt").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.owner), id, ProofKind.WORK, file("a.pdf", "application/pdf"), true))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("vérification");
        assertThatThrownBy(() -> f.proofService.remove(f.viewer(f.owner), id, f.proofs.findByDepot(id).get(0).getId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("removing a proof deletes its row and its private file, and only through its own depot")
    void removes() {
        Long id = draft();
        Long other = f.draft(f.owner, "Autre").depot().getId();
        DepotProof proof = f.proofService.add(f.viewer(f.owner), id, ProofKind.IDENTITY, file("cni.pdf", "application/pdf"), true);

        assertThatThrownBy(() -> f.proofService.remove(f.viewer(f.owner), other, proof.getId())).isInstanceOf(NotFoundException.class);
        f.proofService.remove(f.viewer(f.owner), id, proof.getId());

        assertThat(f.proofs.findByDepot(id)).isEmpty();
        assertThat(f.privateStorage.has(proof.getStorageKey())).isFalse();
    }

    @Test
    @DisplayName("an admin can read the proofs but not add or remove them; a stranger is told the depot does not exist")
    void whoCanDoWhat() {
        Long id = draft();
        DepotProof proof = f.proofService.add(f.viewer(f.owner), id, ProofKind.IDENTITY, file("cni.pdf", "application/pdf"), true);

        assertThat(f.proofService.list(f.viewer(f.admin), id)).hasSize(1);
        assertThat(f.proofService.requireDownload(f.viewer(f.admin), id, proof.getId()).filename()).isEqualTo("cni.pdf");
        assertThatThrownBy(() -> f.proofService.add(f.viewer(f.admin), id, ProofKind.WORK, file("a.pdf", "application/pdf"), true))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.proofService.list(f.viewer(f.other), id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.proofService.requireDownload(f.viewer(f.other), id, proof.getId())).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("a proof of a published depot is still private: the public cannot list it")
    void publishedDepotsKeepTheirProofsPrivate() {
        Long id = f.published(f.owner, "Publié").depot().getId();

        assertThatThrownBy(() -> f.proofService.list(f.viewer(f.other), id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.proofService.list(com.grioteproject.platform.shared.publication.Viewer.anonymous(), id))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("deleting a depot, or the account that owns it, also erases its proofs from the private storage")
    void proofsDieWithTheirDepot() {
        Long gone = draft();
        Long kept = f.draft(f.other, "Autre membre").depot().getId();
        f.proofService.add(f.viewer(f.owner), gone, ProofKind.IDENTITY, file("cni.pdf", "application/pdf"), true);
        f.proofService.add(f.viewer(f.other), kept, ProofKind.IDENTITY, file("cni.pdf", "application/pdf"), true);

        f.service.delete(f.viewer(f.owner), gone);

        assertThat(f.proofs.findByDepot(gone)).isEmpty();
        assertThat(f.privateStorage.count()).isEqualTo(1);

        f.service.discardOwnedBy(f.other.getId());
        assertThat(f.privateStorage.count()).isZero();
    }
}
