package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Year;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AcademicDetailsTest {

    private static AcademicDetails complete() {
        return new AcademicDetails(AcademicLevel.MASTER, InstitutionType.PUBLIC, "Université de Yaoundé I",
                "Sciences de l'éducation", 2024, "Français", null);
    }

    @Test
    @DisplayName("a draft may have no details at all, and lists everything it still needs")
    void emptyDetailsListWhatIsMissing() {
        AcademicDetails none = AcademicDetails.none();

        assertThat(none.isComplete()).isFalse();
        assertThat(none.missing()).containsExactly("le niveau", "le type d'établissement", "l'établissement",
                "l'année de soutenance", "la langue");
    }

    @Test
    @DisplayName("the supervisor and the legacy discipline are the optional fields")
    void supervisorIsOptional() {
        assertThat(complete().isComplete()).isTrue();
        assertThat(complete().supervisor()).isNull();
    }

    @Test
    @DisplayName("blank text counts as missing and given text is trimmed")
    void textIsNormalised() {
        AcademicDetails details = new AcademicDetails(AcademicLevel.MASTER, InstitutionType.PRIVATE, "  ISTDI  ",
                "   ", 2020, "Français", "");

        assertThat(details.institution()).isEqualTo("ISTDI");
        assertThat(details.discipline()).isNull();
        assertThat(details.supervisor()).isNull();
        assertThat(details.missing()).isEmpty();
    }

    @Test
    @DisplayName("the defence year cannot predate 1950 nor lie in the future: only defended works are accepted")
    void defenseYearIsBounded() {
        assertThatThrownBy(() -> new AcademicDetails(null, null, null, null, 1949, null, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> new AcademicDetails(null, null, null, null, Year.now().getValue() + 1, null, null))
                .isInstanceOf(BadRequestException.class);
        assertThat(new AcademicDetails(null, null, null, null, Year.now().getValue(), null, null).defenseYear())
                .isEqualTo(Year.now().getValue());
    }

    @Test
    @DisplayName("an over-long text is refused with its field named")
    void longTextIsRefused() {
        assertThatThrownBy(() -> new AcademicDetails(null, null, "x".repeat(256), null, null, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("L'établissement");
    }

    @Test
    @DisplayName("changes replace only the fields they give and keep the others")
    void changesKeepWhatTheyDoNotGive() {
        AcademicDetails current = complete();
        AcademicDetails changes = new AcademicDetails(null, null, null, "Droit", null, null, "Pr. Mballa");

        AcademicDetails merged = current.overriddenBy(changes);

        assertThat(merged.discipline()).isEqualTo("Droit");
        assertThat(merged.supervisor()).isEqualTo("Pr. Mballa");
        assertThat(merged.institution()).isEqualTo("Université de Yaoundé I");
        assertThat(merged.level()).isEqualTo(AcademicLevel.MASTER);
        assertThat(current.discipline()).isEqualTo("Sciences de l'éducation");
        assertThat(current.overriddenBy(AcademicDetails.none())).isEqualTo(current);
    }

    @Test
    @DisplayName("a publication needs a research unit, a year and a language, and nothing of a thesis' school or level")
    void publicationNeeds() {
        assertThat(AcademicDetails.none().missing(DepotKind.PUBLICATION))
                .containsExactly("l'unité de recherche", "l'année de publication", "la langue");
        AcademicDetails complete = new AcademicDetails(null, null, null, null, 2023, "Anglais", null,
                "Laboratoire de cybersécurité", null, "Revue africaine d'informatique");

        assertThat(complete.missing(DepotKind.PUBLICATION)).isEmpty();
        assertThat(complete.missing(DepotKind.THESIS)).contains("le niveau", "l'établissement");
    }

    @Test
    @DisplayName("a DOI is kept bare whether it is given as a link or with a prefix, and a wrong one is refused")
    void doiIsNormalised() {
        for (String given : new String[]{"10.1000/xyz123", " https://doi.org/10.1000/xyz123 ", "doi: 10.1000/xyz123", "HTTP://dx.doi.org/10.1000/xyz123"}) {
            assertThat(new AcademicDetails(null, null, null, null, null, null, null, null, given, null).doi()).isEqualTo("10.1000/xyz123");
        }
        assertThat(new AcademicDetails(null, null, null, null, null, null, null, null, " ", null).doi()).isNull();
        assertThatThrownBy(() -> new AcademicDetails(null, null, null, null, null, null, null, null, "not a doi", null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("DOI");
    }
}
