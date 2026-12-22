package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaxonomyServiceTest {

    private final InMemoryCategoryStore categories = new InMemoryCategoryStore();
    private final InMemoryTagStore tags = new InMemoryTagStore();
    private final TaxonomyService taxonomy = new TaxonomyServiceImpl(categories, tags);

    @Test
    @DisplayName("a category gets a slug from its name, and a second one with the same name is refused")
    void createsACategory() {
        Category created = taxonomy.createCategory(new CategoryChanges(" Littérature ", "Œuvres", "#C48B1A"));

        assertThat(categories.stored(created.getId()).getSlug()).isEqualTo("litterature");
        assertThat(created.getName()).isEqualTo("Littérature");
        assertThat(created.getColor()).isEqualTo("#C48B1A");
        assertThatThrownBy(() -> taxonomy.createCategory(new CategoryChanges("LITTÉRATURE", null, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("a member's new field is created as proposed, an existing one is returned as it is, and an admin edit reviews it")
    void membersProposeACategory() {
        Category existing = taxonomy.createCategory(new CategoryChanges("Cybersécurité", null, null));

        assertThat(taxonomy.proposeCategory(7L, " cybersécurité ").getId()).isEqualTo(existing.getId());
        assertThat(categories.stored(existing.getId()).getProposedBy()).isNull();

        Category proposed = taxonomy.proposeCategory(7L, "Quantique");
        assertThat(categories.stored(proposed.getId()).getProposedBy()).isEqualTo(7L);
        assertThat(categories.stored(proposed.getId()).getSlug()).isEqualTo("quantique");

        taxonomy.updateCategory(proposed.getId(), new CategoryChanges("Informatique quantique", null, null));
        assertThat(categories.stored(proposed.getId()).getProposedBy()).isNull();
    }

    @Test
    @DisplayName("a member's new keyword is created as proposed, renaming it reviews it")
    void membersProposeATag() {
        Tag proposed = taxonomy.proposeTag(7L, "Rust");
        assertThat(tags.stored(proposed.getId()).getProposedBy()).isEqualTo(7L);
        assertThat(taxonomy.proposeTag(8L, "rust").getId()).isEqualTo(proposed.getId());

        taxonomy.renameTag(proposed.getId(), "Rust lang");
        assertThat(tags.stored(proposed.getId()).getProposedBy()).isNull();
        assertThatThrownBy(() -> taxonomy.proposeTag(7L, " ")).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("a member cannot add more than ten new fields and ten new keywords a day")
    void proposalsAreBounded() {
        for (int i = 0; i < TaxonomyServiceImpl.PROPOSALS_PER_DAY; i++) {
            taxonomy.proposeCategory(7L, "Domaine " + i);
            taxonomy.proposeTag(7L, "mot " + i);
        }

        assertThatThrownBy(() -> taxonomy.proposeCategory(7L, "Un de trop")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> taxonomy.proposeTag(7L, "un de trop")).isInstanceOf(BadRequestException.class);
        assertThat(taxonomy.proposeCategory(7L, "Domaine 3").getName()).isEqualTo("Domaine 3");
        assertThat(taxonomy.proposeCategory(8L, "Autre membre").getName()).isEqualTo("Autre membre");
    }

    @Test
    @DisplayName("a category needs a name and a colour in the #RRGGBB form")
    void validatesACategory() {
        assertThatThrownBy(() -> taxonomy.createCategory(new CategoryChanges(" ", null, null))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> taxonomy.createCategory(new CategoryChanges("Art", null, "red"))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> taxonomy.createCategory(new CategoryChanges("x".repeat(101), null, null))).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("an update changes only what it names; renaming moves the slug, a blank description clears it")
    void updatesACategory() {
        Category art = taxonomy.createCategory(new CategoryChanges("Art", "Beaux-arts", "#112233"));

        taxonomy.updateCategory(art.getId(), new CategoryChanges(null, " ", null));
        assertThat(categories.stored(art.getId()).getDescription()).isNull();
        assertThat(categories.stored(art.getId()).getName()).isEqualTo("Art");
        assertThat(categories.stored(art.getId()).getColor()).isEqualTo("#112233");

        taxonomy.updateCategory(art.getId(), new CategoryChanges("Arts visuels", null, null));
        assertThat(categories.stored(art.getId()).getSlug()).isEqualTo("arts-visuels");
    }

    @Test
    @DisplayName("renaming a category to another one's name is refused, to its own name is fine")
    void renameConflicts() {
        Category art = taxonomy.createCategory(new CategoryChanges("Art", null, null));
        taxonomy.createCategory(new CategoryChanges("Science", null, null));

        assertThatThrownBy(() -> taxonomy.updateCategory(art.getId(), new CategoryChanges("science", null, null)))
                .isInstanceOf(ConflictException.class);
        taxonomy.updateCategory(art.getId(), new CategoryChanges("ART", null, null));
    }

    @Test
    @DisplayName("an unknown category is not found for an update or a delete")
    void unknownCategory() {
        assertThatThrownBy(() -> taxonomy.updateCategory(9L, new CategoryChanges("x", null, null))).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> taxonomy.deleteCategory(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("tags are unique by name, ignoring case, and keep a slug")
    void tagsAreUnique() {
        Tag afrique = taxonomy.createTag(" Afrique ");

        assertThat(tags.stored(afrique.getId()).getSlug()).isEqualTo("afrique");
        assertThatThrownBy(() -> taxonomy.createTag("AFRIQUE")).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> taxonomy.createTag("")).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("a tag can be renamed and deleted")
    void renamesAndDeletesATag() {
        Tag tag = taxonomy.createTag("Culture");

        taxonomy.renameTag(tag.getId(), "Cultures");
        assertThat(tags.stored(tag.getId()).getSlug()).isEqualTo("cultures");

        taxonomy.deleteTag(tag.getId());
        assertThat(taxonomy.listTags()).isEmpty();
        assertThatThrownBy(() -> taxonomy.deleteTag(tag.getId())).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("requiring tags returns them all or refuses when one is missing")
    void requireTags() {
        Tag a = taxonomy.createTag("A");
        Tag b = taxonomy.createTag("B");

        assertThat(taxonomy.requireTags(List.of(a.getId(), b.getId(), a.getId()))).hasSize(2);
        assertThat(taxonomy.requireTags(null)).isEmpty();
        assertThatThrownBy(() -> taxonomy.requireTags(List.of(a.getId(), 99L))).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("the seed adds what is missing and never overwrites what exists")
    void ensureIsIdempotent() {
        Category existing = taxonomy.createCategory(new CategoryChanges("Art", "Mine", null));
        List<Category> wanted = List.of(
                Category.builder().name("Art").slug("art").description("Theirs").build(),
                Category.builder().name("Science").slug("science").build());
        List<Tag> wantedTags = List.of(Tag.builder().name("Afrique").slug("afrique").build());

        assertThat(taxonomy.ensure(wanted, wantedTags)).isEqualTo(2);
        assertThat(taxonomy.ensure(wanted, wantedTags)).isZero();

        assertThat(categories.stored(existing.getId()).getDescription()).isEqualTo("Mine");
        assertThat(taxonomy.listCategories()).hasSize(2);
    }

    @Test
    @DisplayName("lookups by ids answer in one go, without the unknown ones")
    void lookups() {
        Category art = taxonomy.createCategory(new CategoryChanges("Art", null, null));

        assertThat(taxonomy.findCategories(List.of(art.getId(), 99L))).containsOnlyKeys(art.getId());
        assertThat(taxonomy.findCategories(List.of())).isEmpty();
        assertThat(taxonomy.findTags(List.of())).isEmpty();
    }
}
