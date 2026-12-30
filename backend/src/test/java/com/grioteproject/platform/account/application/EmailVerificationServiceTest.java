package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.mail.domain.VerificationEmail;
import com.grioteproject.platform.shared.exception.BadRequestException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class EmailVerificationServiceTest {

    private final InMemoryAccountStore accounts = new InMemoryAccountStore();
    private final InMemoryAccountTokenStore tokens = new InMemoryAccountTokenStore();
    private final Mailer mail = mock(Mailer.class);
    private final EmailVerificationService verification =
            new EmailVerificationServiceImpl(accounts, tokens, new OneTimeTokens(), mail, AccountMetrics.noop());

    private Account member() {
        return accounts.save(Account.builder().email("awa@example.com").passwordHash("x").firstName("Awa").lastName("D").build());
    }

    private String sentToken() {
        ArgumentCaptor<VerificationEmail> sent = ArgumentCaptor.forClass(VerificationEmail.class);
        verify(mail).send(sent.capture());
        return sent.getValue().token();
    }

    @Test
    @DisplayName("the emailed link confirms the address, once")
    void confirmsOnce() {
        Account account = member();
        verification.send(AccountSummary.of(account));
        String token = sentToken();

        verification.verify(token);

        assertThat(accounts.stored(account.getId()).isEmailVerified()).isTrue();
        assertThatThrownBy(() -> verification.verify(token)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("an unknown or blank link is refused")
    void refusesAnUnknownLink() {
        assertThatThrownBy(() -> verification.verify("nope")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> verification.verify(" ")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> verification.verify(null)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("an expired link is refused and leaves the address unconfirmed")
    void refusesAnExpiredLink() {
        Account account = member();
        verification.send(AccountSummary.of(account));
        String token = sentToken();
        var stored = tokens.all().get(0);
        stored.setExpiresAt(java.time.Instant.now().minusSeconds(1));
        tokens.save(stored);

        assertThatThrownBy(() -> verification.verify(token)).isInstanceOf(BadRequestException.class);
        assertThat(accounts.stored(account.getId()).isEmailVerified()).isFalse();
    }

    @Test
    @DisplayName("a new link is sent to an unconfirmed address, but not twice in a minute")
    void resendHasACooldown() {
        member();

        verification.resend("awa@example.com");
        verification.resend("awa@example.com");

        verify(mail, times(1)).send(any(VerificationEmail.class));
    }

    @Test
    @DisplayName("resending for an unknown or already confirmed address does nothing and says nothing")
    void resendStaysSilent() {
        Account confirmed = member();
        confirmed.setEmailVerified(true);
        accounts.save(confirmed);

        verification.resend("awa@example.com");
        verification.resend("nobody@example.com");

        verify(mail, never()).send(any());
    }
}
