package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.support.Pictures;
import com.grioteproject.platform.mail.domain.ReviewDecisionEmail;
import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.ProofKind;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.ReviewStatus;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

class DepotReviewServiceTest {

    private final DepotFixture f = new DepotFixture();

    @Test
    @DisplayName("only the author sends a draft to review")
    void submit() {
        Long id = f.ready(f.owner, "T").depot().getId();

        assertThatThrownBy(() -> f.review.submit(f.other.getId(), id, true)).isInstanceOf(ForbiddenException.class);
        assertThat(f.review.submit(f.owner.getId(), id, true).depot().getReview().status()).isEqualTo(ReviewStatus.PENDING);
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.PENDING);
        assertThatThrownBy(() -> f.review.submit(f.owner.getId(), id, true)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("a draft missing details, summary or the PDF cannot be sent to review, and the message lists what is missing")
    void submitNeedsACompleteThesis() {
        Long id = f.draft(f.owner, "T").depot().getId();
        f.depots.save(f.depots.stored(id).toBuilder().description(null).build());

        assertThatThrownBy(() -> f.review.submit(f.owner.getId(), id, true)).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("le niveau").hasMessageContaining("l'année de soutenance")
                .hasMessageContaining("le résumé").hasMessageContaining("le mémoire au format PDF");
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.DRAFT);
    }

    @Test
    @DisplayName("nothing is sent without the declaration of rights and of the supervisor's agreement; with it, its date is kept")
    void submissionNeedsTheRightsDeclaration() {
        Long id = f.ready(f.owner, "T").depot().getId();

        assertThatThrownBy(() -> f.review.submit(f.owner.getId(), id, false)).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("encadreur");
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.DRAFT);
        assertThat(f.depots.stored(id).getRightsConfirmedAt()).isNull();

        f.review.submit(f.owner.getId(), id, true);
        assertThat(f.depots.stored(id).getRightsConfirmedAt()).isEqualTo(f.clock.instant());
    }

    @Test
    @DisplayName("while the proofs are optional, a new member sends a complete thesis without any")
    void proofsCanBeOptional() {
        DepotFixture optional = new DepotFixture(false);
        Long id = optional.draft(optional.owner, "T").depot().getId();
        optional.service.update(optional.viewer(optional.owner), id, new DepotChanges(null, "desc", null, null, DepotFixture.details()), null,
                java.util.List.of(DepotFixture.pdf("t.pdf")));

        assertThat(optional.review.listMissingForReview(optional.viewer(optional.owner), id)).isEmpty();
        assertThat(optional.review.submit(optional.owner.getId(), id, true).depot().getReview().status()).isEqualTo(ReviewStatus.PENDING);
    }

    @Test
    @DisplayName("a publication is sent with its research unit and a PDF, whatever the proofs, and says what is missing")
    void publicationNeedsNoProofs() {
        Long id = f.service.create(f.owner.getId(), new DepotDraft("Un papier", null, null, java.util.List.of(), null, null,
                DepotKind.PUBLICATION), null, java.util.List.of()).depot().getId();

        assertThat(f.review.listMissingForReview(f.viewer(f.owner), id))
                .containsExactly("l'unité de recherche", "l'année de publication", "la langue", "le résumé", "le texte au format PDF");

        AcademicDetails details = new AcademicDetails(null, null, null, null, 2024, "Anglais", null, "Laboratoire LIRIMA", "10.1000/abc", "JAIT");
        f.service.update(f.viewer(f.owner), id, new DepotChanges(null, "A summary", null, null, details), null,
                java.util.List.of(DepotFixture.pdf("paper.pdf")));

        assertThat(f.review.listMissingForReview(f.viewer(f.owner), id)).isEmpty();
        assertThat(f.review.submit(f.owner.getId(), id, true).depot().getReview().status()).isEqualTo(ReviewStatus.PENDING);
        assertThat(f.depots.stored(id).getKind()).isEqualTo(DepotKind.PUBLICATION);
        assertThat(f.depots.stored(id).getDetails().researchUnit()).isEqualTo("Laboratoire LIRIMA");
    }

    @Test
    @DisplayName("a member nobody has vouched for must also give identity, enrolment and work proofs, and is told which")
    void aNewMemberNeedsAllTheProofs() {
        Long id = f.draft(f.owner, "T").depot().getId();
        f.service.update(f.viewer(f.owner), id, new DepotChanges(null, "desc", null, null, DepotFixture.details()), null,
                java.util.List.of(DepotFixture.pdf("t.pdf")));
        f.proof(id, ProofKind.WORK);

        assertThatThrownBy(() -> f.review.submit(f.owner.getId(), id, true)).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("une pièce d'identité").hasMessageContaining("un justificatif de scolarité")
                .hasMessageNotContaining("une preuve de la soutenance");
        assertThat(f.review.listMissingForReview(f.viewer(f.owner), id))
                .containsExactly("une pièce d'identité", "un justificatif de scolarité");

        f.proof(id, ProofKind.IDENTITY);
        f.proof(id, ProofKind.ENROLMENT);

        assertThat(f.review.listMissingForReview(f.viewer(f.owner), id)).isEmpty();
        assertThat(f.review.submit(f.owner.getId(), id, true).depot().getReview().status()).isEqualTo(ReviewStatus.PENDING);
    }

    @Test
    @DisplayName("a verified author only gives the proof of the soutenance, an admin does too")
    void aVerifiedAuthorGivesTheWorkProofOnly() {
        f.accounts.save(f.accounts.findById(f.owner.getId()).orElseThrow().toBuilder().role(Role.AUTHOR).build());
        Long id = f.draft(f.owner, "T").depot().getId();
        f.service.update(f.viewer(f.owner), id, new DepotChanges(null, "desc", null, null, DepotFixture.details()), null,
                java.util.List.of(DepotFixture.pdf("t.pdf")));

        assertThat(f.review.listMissingForReview(f.viewer(f.owner), id)).containsExactly("une preuve de la soutenance");
        f.proof(id, ProofKind.WORK);
        assertThat(f.review.listMissingForReview(f.viewer(f.owner), id)).isEmpty();
    }

    @Test
    @DisplayName("only the owner or an admin can ask what a depot is missing: for anyone else it does not exist")
    void readinessIsPrivate() {
        Long id = f.draft(f.owner, "T").depot().getId();

        assertThat(f.review.listMissingForReview(f.viewer(f.admin), id)).isNotEmpty();
        assertThatThrownBy(() -> f.review.listMissingForReview(f.viewer(f.other), id))
                .isInstanceOf(com.grioteproject.platform.shared.exception.NotFoundException.class);
    }

    @Test
    @DisplayName("an appendix is not the thesis: without a PDF the depot is still refused")
    void anAppendixIsNotTheThesis() {
        DepotView created = f.service.create(f.owner.getId(), new DepotDraft("T", "desc", null, null, DepotFixture.details(), null), null,
                java.util.List.of(new com.grioteproject.platform.storage.domain.Upload("annexe.png", "image/png", Pictures.png(1))));

        assertThatThrownBy(() -> f.review.submit(f.owner.getId(), created.depot().getId(), true))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("le mémoire au format PDF");
    }

    @Test
    @DisplayName("approving publishes the depot, stamps the date and tells its author")
    void approve() {
        Long id = f.ready(f.owner, "Mon dépôt").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        DepotView approved = f.review.approve(f.admin.getId(), id, DepotFixture.ALL_CHECKED);

        assertThat(approved.depot().getReview().status()).isEqualTo(ReviewStatus.PUBLISHED);
        assertThat(approved.depot().getReview().publishedAt()).isEqualTo(f.clock.instant());
        ArgumentCaptor<ReviewDecisionEmail> sent = ArgumentCaptor.forClass(ReviewDecisionEmail.class);
        verify(f.mail).send(sent.capture());
        assertThat(sent.getValue().to()).isEqualTo("owner@example.com");
        assertThat(sent.getValue().approved()).isTrue();
        assertThat(sent.getValue().title()).isEqualTo("Mon dépôt");
        assertThat(sent.getValue().path()).isEqualTo("/depots/" + id);
    }

    @Test
    @DisplayName("the first accepted thesis turns the member into a verified author; a rejection does not")
    void approvalMakesAnAuthor() {
        Long rejected = f.ready(f.owner, "Refusé").depot().getId();
        f.review.submit(f.owner.getId(), rejected, true);
        f.review.reject(f.admin.getId(), rejected, "Illisible");
        assertThat(f.accounts.findById(f.owner.getId()).orElseThrow().getRole()).isEqualTo(Role.USER);

        Long id = f.ready(f.owner, "Accepté").depot().getId();
        f.review.submit(f.owner.getId(), id, true);
        f.review.approve(f.admin.getId(), id, DepotFixture.ALL_CHECKED);

        assertThat(f.accounts.findById(f.owner.getId()).orElseThrow().getRole()).isEqualTo(Role.AUTHOR);
        assertThat(f.accounts.findById(f.other.getId()).orElseThrow().getRole()).isEqualTo(Role.USER);
    }

    @Test
    @DisplayName("an admin who deposits a thesis stays an admin when a colleague accepts it")
    void anAdminStaysAnAdmin() {
        Account colleague = f.account("colleague@example.com", Role.ADMIN);
        Long id = f.ready(f.admin, "Thèse de l'équipe").depot().getId();
        f.review.submit(f.admin.getId(), id, true);
        f.review.approve(colleague.getId(), id, DepotFixture.ALL_CHECKED);

        assertThat(f.accounts.findById(f.admin.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("a thesis is published only once the reviewer confirmed every check, and the message lists those missing")
    void approvalNeedsEveryCheck() {
        Long id = f.ready(f.owner, "Mon mémoire").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        assertThatThrownBy(() -> f.review.approve(f.admin.getId(), id, ReviewChecklist.none()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("l'identité du déposant")
                .hasMessageContaining("les justificatifs").hasMessageContaining("l'originalité");
        assertThatThrownBy(() -> f.review.approve(f.admin.getId(), id, new ReviewChecklist(true, true, false)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("l'originalité")
                .hasMessageNotContaining("les justificatifs");
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.PENDING);
    }

    @Test
    @DisplayName("the identity check is not asked again for a verified author")
    void aVerifiedAuthorSkipsTheIdentityCheck() {
        f.accounts.save(f.accounts.findById(f.owner.getId()).orElseThrow().toBuilder().role(Role.AUTHOR).build());
        Long id = f.ready(f.owner, "Second mémoire").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        DepotView approved = f.review.approve(f.admin.getId(), id, new ReviewChecklist(false, true, true));

        assertThat(approved.depot().getReview().status()).isEqualTo(ReviewStatus.PUBLISHED);
    }

    @Test
    @DisplayName("a decision keeps its trace: who decided, when, and what they confirmed")
    void aDecisionKeepsItsTrace() {
        Long id = f.ready(f.owner, "Tracé").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        f.review.approve(f.admin.getId(), id, new ReviewChecklist(true, true, true));

        var trace = f.depots.stored(id).getVerification();
        assertThat(trace.reviewedBy()).isEqualTo(f.admin.getId());
        assertThat(trace.reviewedAt()).isEqualTo(f.clock.instant());
        assertThat(trace.identityChecked() && trace.proofsChecked() && trace.originalityChecked()).isTrue();
    }

    @Test
    @DisplayName("nobody decides on their own thesis, and only a pending one can be decided")
    void ownThesisAndPendingOnly() {
        Long mine = f.ready(f.admin, "Thèse de l'admin").depot().getId();
        f.review.submit(f.admin.getId(), mine, true);
        Long draft = f.ready(f.owner, "Brouillon").depot().getId();

        assertThatThrownBy(() -> f.review.approve(f.admin.getId(), mine, DepotFixture.ALL_CHECKED))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.review.approve(f.admin.getId(), draft, DepotFixture.ALL_CHECKED))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("pas en attente");
        assertThatThrownBy(() -> f.review.reject(f.admin.getId(), draft, "Non")).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("a refusal must say why")
    void aRefusalNeedsAReason() {
        Long id = f.ready(f.owner, "T").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        assertThatThrownBy(() -> f.review.reject(f.admin.getId(), id, "   ")).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("motif");
        assertThatThrownBy(() -> f.review.reject(f.admin.getId(), id, null)).isInstanceOf(BadRequestException.class);
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.PENDING);
    }

    @Test
    @DisplayName("asking for changes sends the thesis back with the note, tells the author, and lets them submit again")
    void requestChanges() {
        Long id = f.ready(f.owner, "Mon mémoire").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        DepotView asked = f.review.requestChanges(f.admin.getId(), id, "  Joignez la page de garde signée ");

        assertThat(asked.depot().getReview().status()).isEqualTo(ReviewStatus.CHANGES_REQUESTED);
        assertThat(asked.depot().getReview().rejectionReason()).isEqualTo("Joignez la page de garde signée");
        ArgumentCaptor<com.grioteproject.platform.mail.domain.ChangesRequestedEmail> sent =
                ArgumentCaptor.forClass(com.grioteproject.platform.mail.domain.ChangesRequestedEmail.class);
        verify(f.mail).send(sent.capture());
        assertThat(sent.getValue().to()).isEqualTo("owner@example.com");
        assertThat(sent.getValue().note()).isEqualTo("Joignez la page de garde signée");
        assertThat(sent.getValue().path()).isEqualTo("/depots/" + id);
        assertThat(f.review.submit(f.owner.getId(), id, true).depot().getReview().status()).isEqualTo(ReviewStatus.PENDING);
        assertThatThrownBy(() -> f.review.requestChanges(f.admin.getId(), id + 100, "x")).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("rejecting keeps the reason, tells the author, and lets them submit again")
    void reject() {
        Long id = f.ready(f.owner, "T").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        DepotView rejected = f.review.reject(f.admin.getId(), id, "  Document illisible ");

        assertThat(rejected.depot().getReview().status()).isEqualTo(ReviewStatus.REJECTED);
        assertThat(f.depots.stored(id).getReview().rejectionReason()).isEqualTo("Document illisible");
        ArgumentCaptor<ReviewDecisionEmail> sent = ArgumentCaptor.forClass(ReviewDecisionEmail.class);
        verify(f.mail).send(sent.capture());
        assertThat(sent.getValue().approved()).isFalse();
        assertThat(sent.getValue().reason()).isEqualTo("Document illisible");
        assertThat(f.review.submit(f.owner.getId(), id, true).depot().getReview().status()).isEqualTo(ReviewStatus.PENDING);
    }

    @Test
    @DisplayName("archiving and unarchiving move a depot out of and back into publication, keeping its date")
    void archive() {
        DepotView published = f.published(f.owner, "T");
        Long id = published.depot().getId();

        assertThat(f.review.archive(id).depot().getReview().status()).isEqualTo(ReviewStatus.ARCHIVED);
        DepotView back = f.review.unarchive(id);

        assertThat(back.depot().getReview().status()).isEqualTo(ReviewStatus.PUBLISHED);
        assertThat(back.depot().getReview().publishedAt()).isEqualTo(published.depot().getReview().publishedAt());
        assertThatThrownBy(() -> f.review.unarchive(id)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("an unknown depot is not found")
    void unknown() {
        assertThatThrownBy(() -> f.review.approve(f.admin.getId(), 99L, DepotFixture.ALL_CHECKED)).isInstanceOf(NotFoundException.class);
    }
}
