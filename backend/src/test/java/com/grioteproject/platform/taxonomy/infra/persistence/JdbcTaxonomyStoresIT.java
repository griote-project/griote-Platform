package com.grioteproject.platform.taxonomy.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.support.PostgresIT;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;
import com.grioteproject.platform.taxonomy.domain.model.Tag;
import com.grioteproject.platform.taxonomy.domain.port.CategoryStore;
import com.grioteproject.platform.taxonomy.domain.port.InstitutionStore;
import com.grioteproject.platform.taxonomy.domain.port.TagStore;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class JdbcTaxonomyStoresIT extends PostgresIT {

    @Autowired
    private CategoryStore categories;
    @Autowired
    private TagStore tags;
    @Autowired
    private InstitutionStore institutions;
    @Autowired
    private AccountStore accounts;

    private Category category(String name, String slug) {
        return categories.save(Category.builder().name(name).slug(slug).description("d").color("#112233").build());
    }

    @Test
    @DisplayName("a category round-trips, updates in place and is found by name (any case) and slug")
    void categoryRoundTrip() {
        Category saved = category("Zoologie", "zoologie");

        Category read = categories.findById(saved.getId()).orElseThrow();
        assertThat(read.getName()).isEqualTo("Zoologie");
        assertThat(read.getSlug()).isEqualTo("zoologie");
        assertThat(read.getDescription()).isEqualTo("d");
        assertThat(read.getColor()).isEqualTo("#112233");

        read.setName("Zoologie 2");
        read.setColor(null);
        categories.save(read);
        assertThat(categories.findById(saved.getId()).orElseThrow().getColor()).isNull();

        assertThat(categories.findByName("zoologie 2")).isPresent();
        assertThat(categories.findBySlug("zoologie")).isPresent();
        assertThat(categories.findBySlug("nope")).isEmpty();
    }

    // A refused statement aborts the transaction, so each rule gets its own test.
    @Test
    @DisplayName("a category name is unique, whatever its case")
    void categoryNameIsUnique() {
        category("Zoologie", "zoologie");

        assertThatThrownBy(() -> category("ZOOLOGIE", "other")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("a category slug is unique")
    void categorySlugIsUnique() {
        category("Zoologie", "zoologie");

        assertThatThrownBy(() -> category("Autre", "zoologie")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("categories are listed by name and fetched by several ids in one query")
    void categoryLists() {
        Category b = category("Bêta", "beta");
        Category a = category("Alpha", "alpha");

        assertThat(categories.findAll()).extracting(Category::getName).containsSubsequence("Alpha", "Bêta");
        assertThat(categories.findAllById(List.of(a.getId(), b.getId(), 0L))).hasSize(2);
        assertThat(categories.findAllById(List.of())).isEmpty();
    }

    @Test
    @DisplayName("a deleted category is gone")
    void categoryDelete() {
        Category saved = category("Zoologie", "zoologie");

        categories.delete(saved.getId());

        assertThat(categories.findById(saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("a tag name is unique, whatever its case")
    void tagNameIsUnique() {
        tags.save(Tag.builder().name("Afrique 2").slug("afrique-2").build());

        assertThatThrownBy(() -> tags.save(Tag.builder().name("afrique 2").slug("x").build())).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("a tag slug is unique")
    void tagSlugIsUnique() {
        tags.save(Tag.builder().name("Afrique 2").slug("afrique-2").build());

        assertThatThrownBy(() -> tags.save(Tag.builder().name("Autre").slug("afrique-2").build())).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("a tag round-trips, updates in place, and is fetched by ids")
    void tagStore() {
        Tag saved = tags.save(Tag.builder().name("Afrique").slug("afrique").build());

        Tag read = tags.findById(saved.getId()).orElseThrow();
        assertThat(read.getName()).isEqualTo("Afrique");
        read.setName("Afrique 2");
        tags.save(read);
        assertThat(tags.findByName("AFRIQUE 2")).isPresent();
        assertThat(tags.findBySlug("afrique")).isPresent();
        assertThat(tags.findAllById(List.of(saved.getId(), 0L))).hasSize(1);

        tags.delete(saved.getId());
        assertThat(tags.findById(saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("who proposed a category or a tag is kept, counted per account over a period, and cleared on review")
    void proposalsAreCounted() {
        Long member = accounts.save(Account.builder().email("p@example.com").passwordHash("x").firstName("A").lastName("B").build()).getId();
        Instant dayAgo = Instant.now().minus(1, ChronoUnit.DAYS);

        categories.save(Category.builder().name("Quantique").slug("quantique").proposedBy(member).build());
        Category old = categories.save(Category.builder().name("Ancien").slug("ancien").proposedBy(member)
                .createdAt(Instant.now().minus(3, ChronoUnit.DAYS)).build());
        categories.save(Category.builder().name("De l'équipe").slug("equipe").build());
        Tag tag = tags.save(Tag.builder().name("Rust").slug("rust").proposedBy(member).build());

        assertThat(categories.countProposedSince(member, dayAgo)).isEqualTo(1);
        assertThat(tags.countProposedSince(member, dayAgo)).isEqualTo(1);
        assertThat(categories.findById(old.getId()).orElseThrow().getProposedBy()).isEqualTo(member);

        tag.setProposedBy(null);
        tags.save(tag);
        assertThat(tags.findById(tag.getId()).orElseThrow().getProposedBy()).isNull();
        assertThat(tags.countProposedSince(member, dayAgo)).isZero();
    }

    @Test
    @DisplayName("an institution round-trips, is found by name (any case) and slug, listed by name, counted per proposer, deleted")
    void institutionStore() {
        Long member = accounts.save(Account.builder().email("i@example.com").passwordHash("x").firstName("A").lastName("B").build()).getId();
        Institution saved = institutions.save(Institution.builder().name("Université de Test").acronym("UT").slug("universite-de-test")
                .kind(InstitutionKind.PRIVATE).proposedBy(member).build());
        institutions.save(Institution.builder().name("Autre école").slug("autre-ecole").kind(InstitutionKind.PUBLIC).build());

        Institution read = institutions.findById(saved.getId()).orElseThrow();
        assertThat(read.getKind()).isEqualTo(InstitutionKind.PRIVATE);
        assertThat(read.getAcronym()).isEqualTo("UT");
        assertThat(read.getProposedBy()).isEqualTo(member);
        assertThat(institutions.findAll()).extracting(Institution::getName).containsSubsequence("Autre école", "Université de Test");
        assertThat(institutions.findByName("UNIVERSITÉ DE TEST")).isPresent();
        assertThat(institutions.findBySlug("autre-ecole")).isPresent();
        assertThat(institutions.countProposedSince(member, Instant.now().minus(1, ChronoUnit.DAYS))).isEqualTo(1);

        read.setProposedBy(null);
        read.setAcronym(null);
        institutions.save(read);
        assertThat(institutions.findById(saved.getId()).orElseThrow().getAcronym()).isNull();
        assertThat(institutions.countProposedSince(member, Instant.now().minus(1, ChronoUnit.DAYS))).isZero();

        institutions.delete(saved.getId());
        assertThat(institutions.findById(saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("an institution name is unique, whatever its case")
    void institutionNameIsUnique() {
        institutions.save(Institution.builder().name("Université X").slug("x").kind(InstitutionKind.PUBLIC).build());

        assertThatThrownBy(() -> institutions.save(Institution.builder().name("UNIVERSITÉ X").slug("y").kind(InstitutionKind.PUBLIC).build()))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
