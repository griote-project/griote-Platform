package com.grioteproject.platform.site.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SiteEntryTest {

    @ParameterizedTest
    @ValueSource(strings = {"", "contact@griote-project.org", "contact@mail.griote-project.org"})
    void keepsAnAddressOrNothing(String email) {
        assertThat(new SiteEntry("contact.email", email).value()).isEqualTo(email);
    }

    @ParameterizedTest
    @ValueSource(strings = {"contact", "contact@griote", "contact@griote.", "a@b@griote.org"})
    void refusesWhatIsNotAnAddress(String email) {
        assertThatThrownBy(() -> new SiteEntry("contact.email", email)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void refusesTheLongestHostileAddress() {
        String hostile = "!@!" + ".!".repeat(1998) + "@";
        assertThatThrownBy(() -> new SiteEntry("contact.email", hostile)).isInstanceOf(BadRequestException.class);
    }
}
