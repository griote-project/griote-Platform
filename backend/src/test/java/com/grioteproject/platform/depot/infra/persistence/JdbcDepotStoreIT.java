package com.grioteproject.platform.depot.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.DepotSearch;
import com.grioteproject.platform.depot.domain.model.InstitutionType;
import com.grioteproject.platform.depot.domain.model.Verification;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Reviewed;
import com.grioteproject.platform.support.PostgresIT;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;
import com.grioteproject.platform.taxonomy.domain.port.CategoryStore;
import com.grioteproject.platform.taxonomy.domain.port.TagStore;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class JdbcDepotStoreIT extends PostgresIT {

    @Autowired
    private DepotStore depots;
    @Autowired
    private AccountStore accounts;
    @Autowired
    private CategoryStore categories;
    @Autowired
    private TagStore tags;
    @Autowired
    private JdbcClient jdbc;

    private Long account(String email) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName("A").lastName("B").build()).getId();
    }

    private Long tag(String name) {
        return tags.save(Tag.builder().name(name).slug(name.toLowerCase()).build()).getId();
    }

    private Depot depot(Long owner, String title, ReviewStatus status) {
        return depots.save(Depot.builder().ownerId(owner).title(title).slug(title.toLowerCase().replace(' ', '-'))
                .description("desc").review(new Reviewed(status, null, null)).tagIds(new ArrayList<>()).build());
    }

    private DepotDocument document(Long depot, Long uploader, String name) {
        return depots.addDocument(DepotDocument.builder().depotId(depot).uploaderId(uploader).storageKey("key-" + name)
                .filename(name).fileType("application/pdf").fileSize(42L).build());
    }

    @Test
    @DisplayName("a publication keeps its kind, research unit, DOI and venue, and the list can be narrowed to a kind")
    void publicationsRoundTripAndFilter() {
        Long owner = account("paper@example.com");
        Depot thesis = depot(owner, "Un memoire", ReviewStatus.PUBLISHED);
        Depot paper = depots.save(Depot.builder().ownerId(owner).title("Un papier").slug("un-papier").description("desc")
                .kind(DepotKind.PUBLICATION).review(new Reviewed(ReviewStatus.PUBLISHED, null, null)).tagIds(new ArrayList<>())
                .details(new AcademicDetails(null, null, null, null, 2023, "Anglais", null, "Laboratoire X", "10.1000/xyz", "JAIT"))
                .build());

        Depot read = depots.findById(paper.getId()).orElseThrow();
        assertThat(read.getKind()).isEqualTo(DepotKind.PUBLICATION);
        assertThat(read.getDetails().researchUnit()).isEqualTo("Laboratoire X");
        assertThat(read.getDetails().doi()).isEqualTo("10.1000/xyz");
        assertThat(read.getDetails().venue()).isEqualTo("JAIT");
        assertThat(depots.findById(thesis.getId()).orElseThrow().getKind()).isEqualTo(DepotKind.THESIS);

        read.setDetails(read.getDetails().overriddenBy(new AcademicDetails(null, null, null, null, null, null, null, "Laboratoire Y", null, null)));
        depots.save(read);
        assertThat(depots.findById(paper.getId()).orElseThrow().getDetails().researchUnit()).isEqualTo("Laboratoire Y");

        assertThat(depots.search(new DepotSearch(null, null, null, null, true, owner, DepotKind.PUBLICATION)))
                .extracting(Depot::getId).containsExactly(paper.getId());
        assertThat(depots.search(new DepotSearch(null, null, null, null, true, owner, DepotKind.THESIS)))
                .extracting(Depot::getId).containsExactly(thesis.getId());
        assertThat(depots.search(new DepotSearch(null, null, null, null, true, owner))).hasSize(2);
    }

    @Test
    @DisplayName("a depot is found by its slug, and forbidding downloads changes nothing else, nor is undone by a save")
    void slugAndDownloads() {
        Depot thesis = depot(account("slug@example.com"), "Un memoire", ReviewStatus.PUBLISHED);
        assertThat(depots.findBySlug("un-memoire").orElseThrow().isDownloadable()).isTrue();
        assertThat(depots.findBySlug("inconnu")).isEmpty();

        depots.setDownloadable(thesis.getId(), false);
        depots.save(thesis);

        Depot read = depots.findBySlug("un-memoire").orElseThrow();
        assertThat(read.isDownloadable()).isFalse();
        assertThat(read.isPublished()).isTrue();
    }

    @Test
    @DisplayName("the published kinds of several people come together; a draft counts for nothing")
    void publishedKinds() {
        Long both = account("both@example.com");
        Long drafting = account("drafting@example.com");
        depot(both, "Memoire en ligne", ReviewStatus.PUBLISHED);
        depot(both, "Autre memoire", ReviewStatus.PUBLISHED);
        depots.save(Depot.builder().ownerId(both).title("Papier").slug("papier").description("desc").kind(DepotKind.PUBLICATION)
                .review(new Reviewed(ReviewStatus.PUBLISHED, null, null)).tagIds(new ArrayList<>()).build());
        depot(drafting, "Brouillon", ReviewStatus.DRAFT);

        assertThat(depots.findPublishedKinds(List.of(both, drafting)))
                .containsOnlyKeys(both)
                .containsEntry(both, Set.of(DepotKind.THESIS, DepotKind.PUBLICATION));
        assertThat(depots.findPublishedKinds(List.of())).isEmpty();
    }

    @Test
    @DisplayName("the academic details round-trip, are updated by a save, and stay empty on a plain draft")
    void academicDetails() {
        Long owner = account("details@example.com");
        Depot plain = depot(owner, "Sans details", ReviewStatus.DRAFT);
        assertThat(depots.findById(plain.getId()).orElseThrow().getDetails()).isEqualTo(AcademicDetails.none());

        AcademicDetails details = new AcademicDetails(AcademicLevel.MASTER, InstitutionType.PRIVATE,
                "Institut Supérieur", "Droit public", 2021, "Français", "Pr. Ngono");
        plain.setDetails(details);
        depots.save(plain);
        assertThat(depots.findById(plain.getId()).orElseThrow().getDetails()).isEqualTo(details);

        plain.setDetails(AcademicDetails.none());
        depots.save(plain);
        assertThat(depots.findById(plain.getId()).orElseThrow().getDetails()).isEqualTo(AcademicDetails.none());
    }

    @Test
    @DisplayName("the verification trace round-trips, and a depot nobody decided on has none")
    void verificationTrace() {
        Long owner = account("trace@example.com");
        Long reviewer = account("reviewer@example.com");
        Depot depot = depot(owner, "Tracé", ReviewStatus.PENDING);
        assertThat(depots.findById(depot.getId()).orElseThrow().getVerification()).isEqualTo(Verification.none());

        Verification decided = new Verification(reviewer, Instant.parse("2026-06-01T10:00:00Z"), true, true, false);
        depot.setVerification(decided);
        depots.save(depot);

        assertThat(depots.findById(depot.getId()).orElseThrow().getVerification()).isEqualTo(decided);
    }

    @Test
    @DisplayName("a depot can wait for the author to complete it")
    void changesRequestedIsAStatus() {
        Long owner = account("complete@example.com");
        Depot depot = depot(owner, "A compléter", ReviewStatus.CHANGES_REQUESTED);

        assertThat(depots.findById(depot.getId()).orElseThrow().getReview().status()).isEqualTo(ReviewStatus.CHANGES_REQUESTED);
    }

    @Test
    @DisplayName("the search can be narrowed by level")
    void searchesByLevel() {
        Long owner = account("level@example.com");
        Depot master = depot(owner, "Un master", ReviewStatus.PUBLISHED);
        master.setDetails(new AcademicDetails(AcademicLevel.MASTER, null, null, null, null, null, null));
        depots.save(master);
        depot(owner, "Sans niveau", ReviewStatus.PUBLISHED);

        assertThat(ids(depots.search(new DepotSearch(null, null, null, AcademicLevel.MASTER, false, null))))
                .containsExactly(master.getId());
        assertThat(depots.search(new DepotSearch(null, null, null, null, false, null))).hasSize(2);
    }

    @Test
    @DisplayName("a depot round-trips through every column, with its tags and documents")
    void roundTrip() {
        Long owner = account("awa@example.com");
        Category category = categories.save(Category.builder().name("Histoire").slug("histoire").build());
        Long afrique = tag("Afrique");
        Long culture = tag("Culture");
        Instant published = Instant.parse("2026-03-04T05:06:07Z");
        Depot saved = depots.save(Depot.builder().ownerId(owner).categoryId(category.getId()).title("Titre").slug("titre")
                .description("Une description").coverImage("/api/files/cover.png")
                .review(new Reviewed(ReviewStatus.REJECTED, "Trop court", published))
                .tagIds(new ArrayList<>(List.of(culture, afrique))).build());
        document(saved.getId(), owner, "a.pdf");

        Depot read = depots.findById(saved.getId()).orElseThrow();

        assertThat(read.getOwnerId()).isEqualTo(owner);
        assertThat(read.getCategoryId()).isEqualTo(category.getId());
        assertThat(read.getTitle()).isEqualTo("Titre");
        assertThat(read.getSlug()).isEqualTo("titre");
        assertThat(read.getDescription()).isEqualTo("Une description");
        assertThat(read.getCoverImage()).isEqualTo("/api/files/cover.png");
        assertThat(read.getReview()).isEqualTo(new Reviewed(ReviewStatus.REJECTED, "Trop court", published));
        assertThat(read.getTagIds()).containsExactly(afrique, culture);
        assertThat(read.getDocuments()).hasSize(1);
        assertThat(read.getDocuments().get(0).getFilename()).isEqualTo("a.pdf");
        assertThat(read.getDocuments().get(0).getFileSize()).isEqualTo(42L);
        assertThat(read.getDocuments().get(0).getStorageKey()).isEqualTo("key-a.pdf");
        assertThat(read.getViewCount()).isZero();
    }

    @Test
    @DisplayName("an update changes the row and replaces the tags, keeps the slug and leaves the counters alone")
    void update() {
        Long owner = account("awa@example.com");
        Long a = tag("A");
        Long b = tag("B");
        Long c = tag("C");
        Depot saved = depots.save(Depot.builder().ownerId(owner).title("Titre").slug("titre").tagIds(new ArrayList<>(List.of(a, b))).build());
        depots.incrementViews(saved.getId());

        Depot stale = depots.findById(saved.getId()).orElseThrow();
        stale.setTitle("Nouveau");
        stale.setSlug("changed-slug");
        stale.setViewCount(0);
        stale.setTagIds(new ArrayList<>(List.of(b, c)));
        stale.setReview(Reviewed.draft().approve(Instant.parse("2026-01-01T00:00:00Z")));
        depots.save(stale);

        Depot read = depots.findById(saved.getId()).orElseThrow();
        assertThat(read.getTitle()).isEqualTo("Nouveau");
        assertThat(read.getSlug()).isEqualTo("titre");
        assertThat(read.getViewCount()).isEqualTo(1);
        assertThat(read.getTagIds()).containsExactly(b, c);
        assertThat(read.getReview().status()).isEqualTo(ReviewStatus.PUBLISHED);

        read.setTagIds(new ArrayList<>());
        depots.save(read);
        assertThat(depots.findById(saved.getId()).orElseThrow().getTagIds()).isEmpty();
    }

    @Test
    @DisplayName("a slug can be asked about and cannot be used twice")
    void slugs() {
        Long owner = account("awa@example.com");
        depot(owner, "Titre", ReviewStatus.DRAFT);

        assertThat(depots.slugTaken("titre")).isTrue();
        assertThat(depots.slugTaken("autre")).isFalse();
        assertThatThrownBy(() -> depot(owner, "Titre", ReviewStatus.DRAFT)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("the search applies visibility and filters, newest first")
    void search() {
        Long awa = account("awa@example.com");
        Long kofi = account("kofi@example.com");
        Category category = categories.save(Category.builder().name("Histoire").slug("histoire").build());
        Depot awaDraft = depot(awa, "Brouillon awa", ReviewStatus.DRAFT);
        Depot kofiDraft = depot(kofi, "Brouillon kofi", ReviewStatus.DRAFT);
        Depot kofiPublished = depot(kofi, "Publie kofi", ReviewStatus.PUBLISHED);
        kofiPublished.setCategoryId(category.getId());
        depots.save(kofiPublished);

        assertThat(ids(depots.search(new DepotSearch(null, null, null, null, false, null)))).containsExactly(kofiPublished.getId());
        assertThat(ids(depots.search(new DepotSearch(null, null, null, null, false, awa)))).containsExactly(kofiPublished.getId(), awaDraft.getId());
        assertThat(ids(depots.search(new DepotSearch(null, null, null, null, true, awa))))
                .containsExactly(kofiPublished.getId(), kofiDraft.getId(), awaDraft.getId());
        assertThat(ids(depots.search(new DepotSearch(kofi, null, null, null, true, awa)))).containsExactly(kofiPublished.getId(), kofiDraft.getId());
        assertThat(ids(depots.search(new DepotSearch(null, category.getId(), null, null, true, awa)))).containsExactly(kofiPublished.getId());
        assertThat(ids(depots.search(new DepotSearch(null, null, ReviewStatus.DRAFT, null, true, awa))))
                .containsExactly(kofiDraft.getId(), awaDraft.getId());
    }

    @Test
    @DisplayName("tags and documents of a whole list come back with it, whatever its size")
    void searchLoadsChildren() {
        Long owner = account("awa@example.com");
        Long tag = tag("Afrique");
        for (int i = 0; i < 5; i++) {
            Depot depot = depots.save(Depot.builder().ownerId(owner).title("D" + i).slug("d" + i)
                    .review(new Reviewed(ReviewStatus.PUBLISHED, null, null)).tagIds(new ArrayList<>(List.of(tag))).build());
            document(depot.getId(), owner, "a" + i + ".pdf");
            document(depot.getId(), owner, "b" + i + ".pdf");
        }

        List<Depot> found = depots.search(new DepotSearch(null, null, null, null, true, owner));

        assertThat(found).hasSize(5);
        assertThat(found).allSatisfy(depot -> {
            assertThat(depot.getTagIds()).containsExactly(tag);
            assertThat(depot.getDocuments()).hasSize(2);
        });
    }

    @Test
    @DisplayName("counters are incremented in SQL: views on the depot, downloads on the document and the depot")
    void counters() {
        Long owner = account("awa@example.com");
        Depot depot = depot(owner, "Titre", ReviewStatus.PUBLISHED);
        DepotDocument doc = document(depot.getId(), owner, "a.pdf");

        depots.incrementViews(depot.getId());
        depots.incrementViews(depot.getId());
        depots.incrementDownloads(depot.getId(), doc.getId());
        depots.incrementDownloads(depot.getId(), doc.getId());
        depots.incrementDownloads(depot.getId(), 0L);
        depots.incrementDownloads(0L, doc.getId());

        Depot read = depots.findById(depot.getId()).orElseThrow();
        assertThat(read.getViewCount()).isEqualTo(2);
        assertThat(read.getDownloadCount()).isEqualTo(2);
        assertThat(read.getDocuments().get(0).getDownloadCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("a document is found only through its own depot and can be removed")
    void documents() {
        Long owner = account("awa@example.com");
        Depot one = depot(owner, "Un", ReviewStatus.DRAFT);
        Depot two = depot(owner, "Deux", ReviewStatus.DRAFT);
        DepotDocument doc = document(one.getId(), owner, "a.pdf");

        assertThat(depots.findDocument(one.getId(), doc.getId())).isPresent();
        assertThat(depots.findDocument(two.getId(), doc.getId())).isEmpty();

        depots.removeDocument(doc.getId());

        assertThat(depots.findDocument(one.getId(), doc.getId())).isEmpty();
    }

    @Test
    @DisplayName("deleting a depot removes its documents and tag links; deleting an account removes its depots")
    void cascades() {
        Long owner = account("awa@example.com");
        Long tag = tag("Afrique");
        Depot depot = depots.save(Depot.builder().ownerId(owner).title("T").slug("t").tagIds(new ArrayList<>(List.of(tag))).build());
        document(depot.getId(), owner, "a.pdf");
        Depot second = depot(owner, "Deux", ReviewStatus.DRAFT);

        depots.delete(depot.getId());
        assertThat(count("documents")).isZero();
        assertThat(count("depot_tags")).isZero();

        accounts.delete(owner);
        assertThat(depots.findById(second.getId())).isEmpty();
    }

    @Test
    @DisplayName("deleting a category leaves its depots without one, deleting a tag unlinks it")
    void classificationRemoval() {
        Long owner = account("awa@example.com");
        Category category = categories.save(Category.builder().name("Histoire").slug("histoire").build());
        Long tag = tag("Afrique");
        Depot depot = depots.save(Depot.builder().ownerId(owner).categoryId(category.getId()).title("T").slug("t")
                .tagIds(new ArrayList<>(List.of(tag))).build());

        categories.delete(category.getId());
        tags.delete(tag);

        Depot read = depots.findById(depot.getId()).orElseThrow();
        assertThat(read.getCategoryId()).isNull();
        assertThat(read.getTagIds()).isEmpty();
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }

    private static List<Long> ids(List<Depot> found) {
        return found.stream().map(Depot::getId).toList();
    }

    @Test
    @DisplayName("the supervisor's address and the date of the rights declaration round-trip through an insert and an update")
    void rightsDeclaration() {
        java.time.Instant at = java.time.Instant.parse("2026-12-28T10:00:00Z");
        Depot saved = depot(account("rights@example.com"), "Droits", ReviewStatus.DRAFT);
        assertThat(depots.findById(saved.getId()).orElseThrow().getRightsConfirmedAt()).isNull();

        saved.setSupervisorEmail("prof@univ.cm");
        saved.setRightsConfirmedAt(at);
        depots.save(saved);
        Depot read = depots.findById(saved.getId()).orElseThrow();
        assertThat(read.getSupervisorEmail()).isEqualTo("prof@univ.cm");
        assertThat(read.getRightsConfirmedAt()).isEqualTo(at);

        Long copy = depots.save(read.toBuilder().id(null).slug("droits-2").build()).getId();
        assertThat(depots.findById(copy).orElseThrow().getSupervisorEmail()).isEqualTo("prof@univ.cm");
    }
}
