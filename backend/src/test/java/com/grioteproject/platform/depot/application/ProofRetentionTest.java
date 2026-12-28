package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.ProofKind;
import com.grioteproject.platform.depot.domain.model.Verification;
import com.grioteproject.platform.storage.domain.Upload;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ProofRetentionTest {

    private final DepotFixture f = new DepotFixture();
    private final ProofRetention retention = new ProofRetentionImpl(f.proofs, f.proofService, f.clock);

    private Long publishedWithProofs(String title, Instant decidedAt) {
        Long id = f.ready(f.owner, title).depot().getId();
        f.review.submit(f.owner.getId(), id, true);
        f.review.approve(f.admin.getId(), id, DepotFixture.ALL_CHECKED);
        var depot = f.depots.stored(id);
        depot.setVerification(new Verification(f.admin.getId(), decidedAt, true, true, true));
        f.depots.save(depot);
        f.proofService.add(f.viewer(f.admin), id, ProofKind.IDENTITY, new Upload("cni.pdf", "application/pdf", new byte[]{1}), true);
        return id;
    }

    @Test
    @DisplayName("proofs older than the retention are erased, rows and private files, and the depot itself is untouched")
    void erasesTheOldProofs() {
        Long old = f.ready(f.owner, "Ancien").depot().getId();
        f.review.submit(f.owner.getId(), old, true);
        f.review.approve(f.admin.getId(), old, DepotFixture.ALL_CHECKED);
        var depot = f.depots.stored(old);
        depot.setVerification(new Verification(f.admin.getId(), f.clock.instant().minus(Duration.ofDays(31)), true, true, true));
        f.depots.save(depot);
        f.privateStorage.store("cni.pdf", new byte[]{1}, "application/pdf");

        int purged = retention.purgeDecidedMoreThan(30);

        assertThat(purged).isEqualTo(1);
        assertThat(f.proofs.findByDepot(old)).isEmpty();
        assertThat(f.depots.stored(old).getVerification().reviewedBy()).as("the trace of the verification stays").isEqualTo(f.admin.getId());
    }

    @Test
    @DisplayName("recent decisions and theses still under review keep their proofs")
    void keepsTheRecentOnes() {
        Long recent = f.ready(f.owner, "Récent").depot().getId();
        f.review.submit(f.owner.getId(), recent, true);
        f.review.approve(f.admin.getId(), recent, DepotFixture.ALL_CHECKED);
        var depot = f.depots.stored(recent);
        depot.setVerification(new Verification(f.admin.getId(), f.clock.instant().minus(Duration.ofDays(5)), true, true, true));
        f.depots.save(depot);
        Long pending = f.ready(f.other, "En attente").depot().getId();
        f.review.submit(f.other.getId(), pending, true);

        int purged = retention.purgeDecidedMoreThan(30);

        assertThat(purged).isZero();
        assertThat(f.proofs.findByDepot(recent)).isNotEmpty();
        assertThat(f.proofs.findByDepot(pending)).isNotEmpty();
    }
}
