package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstitutionServiceTest {

    private final InMemoryInstitutionStore store = new InMemoryInstitutionStore();
    private final InstitutionService institutions = new InstitutionServiceImpl(store);

    @Test
    @DisplayName("an institution gets a slug from its name, needs a kind, and a second one with the same name is refused")
    void createsAnInstitution() {
        Institution created = institutions.createInstitution(new InstitutionChanges(" Université de Douala ", " UD ", InstitutionKind.PUBLIC));

        assertThat(store.stored(created.getId()).getSlug()).isEqualTo("universite-de-douala");
        assertThat(created.getName()).isEqualTo("Université de Douala");
        assertThat(created.getAcronym()).isEqualTo("UD");
        assertThatThrownBy(() -> institutions.createInstitution(new InstitutionChanges("UNIVERSITÉ DE DOUALA", null, InstitutionKind.PUBLIC)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> institutions.createInstitution(new InstitutionChanges("Autre", null, null))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> institutions.createInstitution(new InstitutionChanges(" ", null, InstitutionKind.PRIVATE))).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("a member's school is created as proposed, an existing one is returned as it is, and an admin edit reviews it")
    void membersProposeAnInstitution() {
        Institution existing = institutions.createInstitution(new InstitutionChanges("Université de Buea", "UB", InstitutionKind.PUBLIC));

        assertThat(institutions.proposeInstitution(7L, " université de buea ", InstitutionKind.PRIVATE).getId()).isEqualTo(existing.getId());
        assertThat(store.stored(existing.getId()).getKind()).isEqualTo(InstitutionKind.PUBLIC);

        Institution proposed = institutions.proposeInstitution(7L, "Institut Supérieur de Bafoussam", InstitutionKind.PRIVATE);
        assertThat(store.stored(proposed.getId()).getProposedBy()).isEqualTo(7L);
        assertThat(store.stored(proposed.getId()).getKind()).isEqualTo(InstitutionKind.PRIVATE);
        assertThatThrownBy(() -> institutions.proposeInstitution(7L, "Sans type", null)).isInstanceOf(BadRequestException.class);

        institutions.updateInstitution(proposed.getId(), new InstitutionChanges("Institut Supérieur de Bafoussam (ISB)", null, null));
        assertThat(store.stored(proposed.getId()).getProposedBy()).isNull();
        assertThat(store.stored(proposed.getId()).getSlug()).isEqualTo("institut-superieur-de-bafoussam-isb");
    }

    @Test
    @DisplayName("a member cannot add more than ten schools a day")
    void proposalsAreBounded() {
        for (int i = 0; i < InstitutionServiceImpl.PROPOSALS_PER_DAY; i++) {
            institutions.proposeInstitution(7L, "École " + i, InstitutionKind.PRIVATE);
        }

        assertThatThrownBy(() -> institutions.proposeInstitution(7L, "Une de trop", InstitutionKind.PRIVATE)).isInstanceOf(BadRequestException.class);
        assertThat(institutions.proposeInstitution(7L, "École 3", InstitutionKind.PRIVATE).getName()).isEqualTo("École 3");
        assertThat(institutions.proposeInstitution(8L, "Autre membre", InstitutionKind.PUBLIC).getName()).isEqualTo("Autre membre");
    }

    @Test
    @DisplayName("an update changes only what it names, a blank acronym clears it, a name taken by another is refused")
    void updatesAnInstitution() {
        Institution a = institutions.createInstitution(new InstitutionChanges("École A", "EA", InstitutionKind.PUBLIC));
        institutions.createInstitution(new InstitutionChanges("École B", null, InstitutionKind.PUBLIC));

        institutions.updateInstitution(a.getId(), new InstitutionChanges(null, " ", InstitutionKind.PRIVATE));
        assertThat(store.stored(a.getId()).getAcronym()).isNull();
        assertThat(store.stored(a.getId()).getName()).isEqualTo("École A");
        assertThat(store.stored(a.getId()).getKind()).isEqualTo(InstitutionKind.PRIVATE);
        assertThatThrownBy(() -> institutions.updateInstitution(a.getId(), new InstitutionChanges("école b", null, null))).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> institutions.updateInstitution(99L, new InstitutionChanges("X", null, null))).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("deleting removes it; seeding adds only the names that are missing")
    void deletesAndEnsures() {
        Institution a = institutions.createInstitution(new InstitutionChanges("École A", null, InstitutionKind.PUBLIC));
        institutions.deleteInstitution(a.getId());
        assertThat(institutions.listInstitutions()).isEmpty();

        List<Institution> wanted = List.of(
                Institution.builder().name("École A").slug("ecole-a").kind(InstitutionKind.PUBLIC).build(),
                Institution.builder().name("École B").slug("ecole-b").kind(InstitutionKind.PRIVATE).build());
        assertThat(institutions.ensureInstitutions(wanted)).isEqualTo(2);
        assertThat(institutions.ensureInstitutions(wanted)).isZero();
        assertThatThrownBy(() -> institutions.deleteInstitution(99L)).isInstanceOf(NotFoundException.class);
    }
}
