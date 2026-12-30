package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.model.ProfileSeed;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.mail.domain.VerificationEmail;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ConflictException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SignUpServiceTest {

    private final InMemoryAccountStore accounts = new InMemoryAccountStore();
    private final InMemoryAccountTokenStore tokens = new InMemoryAccountTokenStore();
    private final Fakes.RecordingEvents events = new Fakes.RecordingEvents();
    private final Mailer mail = mock(Mailer.class);
    private final Fakes.PlainHasher hasher = new Fakes.PlainHasher();
    private final SignUpService signUp = new SignUpServiceImpl(accounts, hasher,
            new EmailVerificationServiceImpl(accounts, tokens, new OneTimeTokens(), mail, AccountMetrics.noop()),
            events, AccountMetrics.noop());

    private Registration registration(String email, String password) {
        return new Registration(email, password, " Awa ", "Diallo",
                new ProfileSeed("Cameroun", LocalDate.of(1995, 4, 2), null, null, null, null));
    }

    @Test
    @DisplayName("a sign-up creates an unverified member with a hashed password and a normalised email")
    void createsAMember() {
        AccountSummary summary = signUp.register(registration("  Awa@Example.COM ", "Passw0rd!x"));

        var stored = accounts.stored(summary.id());
        assertThat(stored.getEmail()).isEqualTo("awa@example.com");
        assertThat(stored.getFirstName()).isEqualTo("Awa");
        assertThat(stored.getPasswordHash()).isEqualTo("hashed:Passw0rd!x");
        assertThat(stored.getRole()).isEqualTo(Role.USER);
        assertThat(stored.isEmailVerified()).isFalse();
        assertThat(stored.getTermsAcceptedAt()).isNotNull();
    }

    @Test
    @DisplayName("the profile details travel in the registered event for the member module")
    void publishesTheProfile() {
        AccountSummary summary = signUp.register(registration("awa@example.com", "Passw0rd!x"));

        assertThat(events.registered).hasSize(1);
        assertThat(events.registered.get(0).accountId()).isEqualTo(summary.id());
        assertThat(events.registered.get(0).profile().country()).isEqualTo("Cameroun");
    }

    @Test
    @DisplayName("a verification link is mailed and only its hash is stored")
    void mailsTheLink() {
        signUp.register(registration("awa@example.com", "Passw0rd!x"));

        ArgumentCaptor<VerificationEmail> sent = ArgumentCaptor.forClass(VerificationEmail.class);
        verify(mail).send(sent.capture());
        assertThat(sent.getValue().to()).isEqualTo("awa@example.com");
        assertThat(tokens.all()).hasSize(1);
        assertThat(tokens.all().get(0).getTokenHash()).isNotEqualTo(sent.getValue().token());
    }

    @Test
    @DisplayName("an address already in use is refused, whatever its case")
    void refusesADuplicate() {
        signUp.register(registration("awa@example.com", "Passw0rd!x"));

        assertThatThrownBy(() -> signUp.register(registration("AWA@example.com", "Passw0rd!x")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("a weak password creates nothing and sends nothing")
    void refusesAWeakPassword() {
        assertThatThrownBy(() -> signUp.register(registration("awa@example.com", "password")))
                .isInstanceOf(BadRequestException.class);

        assertThat(accounts.findByEmail("awa@example.com")).isEmpty();
        verify(mail, never()).send(any());
    }
}
