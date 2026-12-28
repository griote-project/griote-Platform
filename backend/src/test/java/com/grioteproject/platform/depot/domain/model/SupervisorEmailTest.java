package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SupervisorEmailTest {

    @ParameterizedTest
    @ValueSource(strings = {"a@b.cm", "prenom.nom@univ-yaounde1.cm", "nom+these@info.univ.edu.cm"})
    void keepsAnAddress(String email) {
        assertThat(SupervisorEmail.clean("  " + email + " ")).isEqualTo(email);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nom", "nom@", "@univ.cm", "nom@univ", "nom@univ.", "nom@.cm",
            "a@b@univ.cm", "a b@univ.cm", "<a@univ.cm>"})
    void refusesWhatIsNotAnAddress(String email) {
        assertThatThrownBy(() -> SupervisorEmail.clean(email)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void isOptional() {
        assertThat(SupervisorEmail.clean(null)).isNull();
        assertThat(SupervisorEmail.clean("  ")).isNull();
    }
}
