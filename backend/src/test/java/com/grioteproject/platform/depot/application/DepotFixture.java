package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountDirectoryImpl;
import com.grioteproject.platform.account.application.AuthorRecognitionImpl;
import com.grioteproject.platform.account.application.InMemoryAccountStore;
import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.DepotProof;
import com.grioteproject.platform.depot.domain.model.DepotViewed;
import com.grioteproject.platform.depot.domain.model.DocumentDownloaded;
import com.grioteproject.platform.depot.domain.model.DocumentUploaded;
import com.grioteproject.platform.depot.domain.model.InstitutionType;
import com.grioteproject.platform.depot.domain.model.ProofKind;
import com.grioteproject.platform.depot.domain.port.DepotEvents;
import com.grioteproject.platform.depot.domain.port.DepotMetrics;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.Upload;
import com.grioteproject.platform.support.InMemoryStorage;
import com.grioteproject.platform.support.MutableClock;
import com.grioteproject.platform.taxonomy.application.CategoryChanges;
import com.grioteproject.platform.taxonomy.application.InMemoryCategoryStore;
import com.grioteproject.platform.taxonomy.application.InMemoryTagStore;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;
import com.grioteproject.platform.taxonomy.application.TaxonomyServiceImpl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;

/** The collaborators every depot use-case test needs, wired the way the application wires them. */
final class DepotFixture {

    static final ReviewChecklist ALL_CHECKED = new ReviewChecklist(true, true, true);

    final InMemoryDepotStore depots = new InMemoryDepotStore();
    final InMemoryStorage storage = new InMemoryStorage();
    final InMemoryProofStore proofs = new InMemoryProofStore(depots);
    final InMemoryStorage documentStorage = new InMemoryStorage();
    final InMemoryStorage privateStorage = new InMemoryStorage();
    final InMemoryAccountStore accounts = new InMemoryAccountStore();
    final AccountDirectory directory = new AccountDirectoryImpl(accounts);
    final TaxonomyService taxonomy = new TaxonomyServiceImpl(new InMemoryCategoryStore(), new InMemoryTagStore());
    final Mailer mail = mock(Mailer.class);
    final Recorder events = new Recorder();
    final MutableClock clock = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
    final InMemoryDownloadTickets tickets = new InMemoryDownloadTickets();

    final DepotReviewService review;
    final DepotDocumentService documents = new DepotDocumentServiceImpl(depots, documentStorage, events, tickets, clock, DepotMetrics.noop());
    final DepotProofService proofService = new DepotProofServiceImpl(depots, proofs, privateStorage);
    final DepotService service = new DepotServiceImpl(depots, taxonomy, directory, storage, documentStorage, events, proofService, DepotMetrics.noop());

    final Account owner = account("owner@example.com", Role.USER);
    final Account other = account("other@example.com", Role.USER);
    final Account admin = account("admin@example.com", Role.ADMIN);

    DepotFixture() {
        this(true);
    }

    DepotFixture(boolean proofsRequired) {
        review = new DepotReviewServiceImpl(depots, taxonomy, directory, new AuthorRecognitionImpl(accounts), proofs, mail, clock, proofsRequired, DepotMetrics.noop());
    }

    Account account(String email, Role role) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName("Awa").lastName("D")
                .role(role).emailVerified(true).build());
    }

    Viewer viewer(Account account) {
        return new Viewer(account.getId(), account.isAdmin());
    }

    static Upload pdf(String name) {
        return new Upload(name, "application/pdf", new byte[]{1, 2, 3});
    }

    Long category(String name) {
        return taxonomy.createCategory(new CategoryChanges(name, null, null)).getId();
    }

    Long tag(String name) {
        return taxonomy.createTag(name).getId();
    }

    DepotView draft(Account by, String title) {
        return service.create(by.getId(), new DepotDraft(title, "desc", null, List.of(), null, null), null, List.of());
    }

    static AcademicDetails details() {
        return new AcademicDetails(AcademicLevel.MASTER, InstitutionType.PUBLIC, "Université de Yaoundé I",
                "Sciences de l'éducation", 2024, "Français", null);
    }

    DepotProof proof(Long depotId, ProofKind kind) {
        return proofs.add(DepotProof.builder().depotId(depotId).kind(kind).storageKey("key").filename(kind + ".pdf").build());
    }

    /** A draft with everything a review asks for: the details, the summary, the PDF and every kind of proof. */
    DepotView ready(Account by, String title) {
        DepotView created = service.create(by.getId(), new DepotDraft(title, "desc", null, List.of(), details(), null), null,
                List.of(pdf(title + ".pdf")));
        for (ProofKind kind : ProofKind.values()) proof(created.depot().getId(), kind);
        return created;
    }

    DepotView published(Account by, String title) {
        DepotView created = ready(by, title);
        review.submit(by.getId(), created.depot().getId(), true);
        return review.approve(admin.getId(), created.depot().getId(), ALL_CHECKED);
    }

    static final class Recorder implements DepotEvents {
        final List<DepotViewed> viewed = new ArrayList<>();
        final List<DocumentDownloaded> downloaded = new ArrayList<>();
        final List<DocumentUploaded> uploaded = new ArrayList<>();

        @Override
        public void viewed(DepotViewed event) {
            viewed.add(event);
        }

        @Override
        public void downloaded(DocumentDownloaded event) {
            downloaded.add(event);
        }

        @Override
        public void uploaded(DocumentUploaded event) {
            uploaded.add(event);
        }
    }
}
