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
                "la discipline", "l'année de soutenance", "la langue");
    }

    @Test
    @DisplayName("the supervisor is the only optional field")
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
        assertThat(details.missing()).containsExactly("la discipline");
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
}
