package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.Upload;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DepotDocumentServiceTest {

    private final DepotFixture f = new DepotFixture();

    @Test
    @DisplayName("the owner adds a document: the file is stored, its size and type recorded, analytics told")
    void adds() {
        Long id = f.draft(f.owner, "T").depot().getId();

        DepotDocument added = f.documents.add(f.viewer(f.owner), id, DepotFixture.pdf("Rapport 2026.PDF"));

        assertThat(added.getId()).isNotNull();
        assertThat(added.getUploaderId()).isEqualTo(f.owner.getId());
        assertThat(added.getFileSize()).isEqualTo(3);
        assertThat(added.fileExtension()).isEqualTo("pdf");
        assertThat(f.documentStorage.has(added.getStorageKey())).isTrue();
        assertThat(f.events.uploaded).hasSize(1);
    }

    @Test
    @DisplayName("a PDF sent with a generic type, as phones do, is accepted and stored as a PDF; another file with that type is refused")
    void acceptsAPdfWhateverItsDeclaredType() {
        Long id = f.draft(f.owner, "T").depot().getId();
        byte[] pdf = "%PDF-1.7\n1 0 obj".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

        DepotDocument added = f.documents.add(f.viewer(f.owner), id, new Upload("memoire.pdf", "application/octet-stream", pdf));

        assertThat(added.getFileType()).isEqualTo("application/pdf");
        assertThatThrownBy(() -> f.documents.add(f.viewer(f.owner), id, new Upload("a.bin", "application/octet-stream", new byte[]{1, 2, 3})))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("someone else cannot add to or remove from a depot, and a missing or forbidden file is refused")
    void guards() {
        Long id = f.draft(f.owner, "T").depot().getId();
        DepotDocument added = f.documents.add(f.viewer(f.owner), id, DepotFixture.pdf("a.pdf"));

        assertThatThrownBy(() -> f.documents.add(f.viewer(f.other), id, DepotFixture.pdf("b.pdf"))).isInstanceOf(NotFoundException.class);
        Long published = f.published(f.owner, "Public").depot().getId();
        assertThatThrownBy(() -> f.documents.add(f.viewer(f.other), published, DepotFixture.pdf("b.pdf"))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.documents.remove(f.viewer(f.other), published, 1L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.documents.add(f.viewer(f.owner), id, null)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.documents.add(f.viewer(f.owner), id, new Upload("a.exe", "application/x-msdownload", new byte[]{1})))
                .isInstanceOf(BadRequestException.class);
        assertThat(f.documentStorage.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("removing a document deletes its row and its file, and only if it belongs to that depot")
    void removes() {
        Long id = f.draft(f.owner, "T").depot().getId();
        Long otherId = f.draft(f.owner, "U").depot().getId();
        DepotDocument added = f.documents.add(f.viewer(f.owner), id, DepotFixture.pdf("a.pdf"));

        assertThatThrownBy(() -> f.documents.remove(f.viewer(f.owner), otherId, added.getId())).isInstanceOf(NotFoundException.class);
        f.documents.remove(f.viewer(f.owner), id, added.getId());

        assertThat(f.depots.documentCount()).isZero();
        assertThat(f.documentStorage.count()).isZero();
    }

    @Test
    @DisplayName("the list of documents follows the depot's visibility and says whether it is published")
    void lists() {
        Long draft = f.draft(f.owner, "T").depot().getId();
        f.documents.add(f.viewer(f.owner), draft, DepotFixture.pdf("a.pdf"));
        f.documents.add(f.viewer(f.owner), draft, DepotFixture.pdf("b.pdf"));

        DocumentList own = f.documents.list(f.viewer(f.owner), draft);

        assertThat(own.depotPublished()).isFalse();
        assertThat(own.documents()).extracting(DepotDocument::getFilename).containsExactly("b.pdf", "a.pdf");
        assertThatThrownBy(() -> f.documents.list(Viewer.anonymous(), draft)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("a member downloads a published document: it counts on the document and the depot and tells analytics")
    void downloads() throws Exception {
        var published = f.published(f.owner, "T").depot();
        Long id = published.getId();
        DepotDocument added = f.depots.stored(id).getDocuments().get(0);

        DocumentDownload file = f.documents.download(f.viewer(f.other), id, added.getId());

        assertThat(file.filename()).isEqualTo("T.pdf");
        assertThat(file.content().readAllBytes()).containsExactly(1, 2, 3);
        assertThat(f.depots.downloads(id)).isEqualTo(1);
        assertThat(f.events.downloaded).hasSize(1);
    }

    @Test
    @DisplayName("the owner and the admins read the file before publication without it counting; others do not see it exist")
    void downloadGuards() {
        Long draft = f.draft(f.owner, "T").depot().getId();
        DepotDocument added = f.documents.add(f.viewer(f.owner), draft, DepotFixture.pdf("a.pdf"));
        Long published = f.published(f.owner, "U").depot().getId();

        assertThat(f.documents.download(f.viewer(f.owner), draft, added.getId()).filename()).isEqualTo("a.pdf");
        assertThat(f.documents.download(f.viewer(f.admin), draft, added.getId()).filename()).isEqualTo("a.pdf");
        assertThatThrownBy(() -> f.documents.download(f.viewer(f.other), draft, added.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.documents.download(Viewer.anonymous(), draft, added.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.documents.download(f.viewer(f.other), published, added.getId())).isInstanceOf(NotFoundException.class);
        assertThat(f.depots.downloads(draft)).isZero();
        assertThat(f.events.downloaded).isEmpty();
    }

    @Test
    @DisplayName("a ticket opens its own document for two minutes, and counts like any download")
    void ticket() throws Exception {
        Long id = f.published(f.owner, "T").depot().getId();
        Long document = f.depots.stored(id).getDocuments().get(0).getId();
        Long another = f.published(f.owner, "U").depot().getId();
        String ticket = f.documents.issueTicket(f.viewer(f.other), id, document);

        f.documents.downloadWith(ticket, id, document).content().close();

        assertThat(f.depots.downloads(id)).isEqualTo(1);
        assertThatThrownBy(() -> f.documents.downloadWith(ticket, another, document)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.documents.downloadWith("made-up", id, document)).isInstanceOf(ForbiddenException.class);
        f.clock.advance(Duration.ofMinutes(2));
        assertThatThrownBy(() -> f.documents.downloadWith(ticket, id, document)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("nobody gets a ticket for what they may not read, and a ticket stops working when the thesis goes offline")
    void ticketGuards() {
        Long draft = f.draft(f.owner, "T").depot().getId();
        Long hidden = f.documents.add(f.viewer(f.owner), draft, DepotFixture.pdf("a.pdf")).getId();
        Long id = f.published(f.owner, "U").depot().getId();
        Long document = f.depots.stored(id).getDocuments().get(0).getId();
        String ticket = f.documents.issueTicket(f.viewer(f.other), id, document);
        f.review.archive(id);

        assertThatThrownBy(() -> f.documents.issueTicket(f.viewer(f.other), draft, hidden)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.documents.issueTicket(f.viewer(f.owner), draft, document)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.documents.downloadWith(ticket, id, document)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("reading online shows the document to whoever may download it, without counting a download")
    void readingIsNotADownload() throws Exception {
        Long id = f.published(f.owner, "T").depot().getId();
        Long document = f.depots.stored(id).getDocuments().get(0).getId();

        f.documents.open(f.viewer(f.other), id, document).content().close();

        assertThat(f.depots.downloads(id)).isZero();
        assertThat(f.events.downloaded).isEmpty();
        Long draft = f.ready(f.owner, "Brouillon").depot().getId();
        Long hidden = f.depots.stored(draft).getDocuments().get(0).getId();
        assertThatThrownBy(() -> f.documents.open(f.viewer(f.other), draft, hidden)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("when the author forbids downloads, a member gets no file by any route but still reads the pages; the owner and admins keep the file")
    void forbiddenDownloads() throws Exception {
        Long id = f.published(f.owner, "T").depot().getId();
        Long document = f.depots.stored(id).getDocuments().get(0).getId();
        String earlier = f.documents.issueTicket(f.viewer(f.other), id, document);

        f.documents.allowDownloads(f.viewer(f.owner), id, false);

        Viewer member = f.viewer(f.other);
        assertThat(f.depots.stored(id).isPublished()).isTrue();
        assertThatThrownBy(() -> f.documents.download(member, id, document)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.documents.open(member, id, document)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.documents.issueTicket(member, id, document)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.documents.downloadWith(earlier, id, document)).isInstanceOf(ForbiddenException.class);
        assertThat(f.documents.requireReadable(member, id, document).getId()).isEqualTo(document);
        f.documents.download(f.viewer(f.owner), id, document).content().close();
        f.documents.open(f.viewer(f.admin), id, document).content().close();
        assertThatThrownBy(() -> f.documents.allowDownloads(member, id, true)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("the pages of a draft are for nobody, its owner included: they open the file itself")
    void pagesOfADraft() {
        Long id = f.ready(f.owner, "Brouillon").depot().getId();
        Long document = f.depots.stored(id).getDocuments().get(0).getId();

        assertThatThrownBy(() -> f.documents.requireReadable(f.viewer(f.owner), id, document)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.documents.requireReadable(f.viewer(f.other), id, document)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("the owner reading their own published thesis is not a download")
    void ownerDoesNotCount() throws Exception {
        Long id = f.published(f.owner, "T").depot().getId();
        DepotDocument added = f.depots.stored(id).getDocuments().get(0);

        f.documents.download(f.viewer(f.owner), id, added.getId()).content().close();

        assertThat(f.depots.downloads(id)).isZero();
    }

    @Test
    @DisplayName("adding or removing a document of a published depot makes it a draft again, so readers never see an unseen change")
    void changingAPublishedDepotReopensIt() {
        Long id = f.published(f.owner, "Publié").depot().getId();

        f.documents.add(f.viewer(f.owner), id, DepotFixture.pdf("annexe.pdf"));
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.DRAFT);
        assertThat(f.depots.stored(id).getReview().publishedAt()).isNotNull();

        Long second = f.published(f.owner, "Autre").depot().getId();
        Long documentId = f.depots.stored(second).getDocuments().get(0).getId();
        f.documents.remove(f.viewer(f.owner), second, documentId);
        assertThat(f.depots.stored(second).getReview().status()).isEqualTo(ReviewStatus.DRAFT);
    }

    @Test
    @DisplayName("while a depot is under review its author cannot change its documents; an admin still can")
    void lockedWhilePending() {
        Long id = f.ready(f.owner, "En relecture").depot().getId();
        f.review.submit(f.owner.getId(), id, true);

        assertThatThrownBy(() -> f.documents.add(f.viewer(f.owner), id, DepotFixture.pdf("a.pdf")))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("vérification");
        assertThat(f.documents.add(f.viewer(f.admin), id, DepotFixture.pdf("correction.pdf")).getFilename()).isEqualTo("correction.pdf");
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.PENDING);
    }
}
