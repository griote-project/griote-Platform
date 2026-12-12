package com.grioteproject.platform.account.api.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private RegisterRequest form(boolean acceptsTerms) {
        return new RegisterRequest("Awa", "Diallo", "awa@example.com", "Passw0rd!x", "Passw0rd!x", acceptsTerms,
                null, null, null, null, null, null);
    }

    @Test
    @DisplayName("an account cannot be opened without accepting the terms of use")
    void requiresTheTerms() {
        assertThat(validator.validate(form(false))).singleElement()
                .satisfies(refused -> assertThat(refused.getPropertyPath()).hasToString("acceptsTerms"));
        assertThat(validator.validate(form(true))).isEmpty();
    }
}
