package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.EmailNotVerifiedException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;
import com.grioteproject.platform.shared.exception.UnauthenticatedException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SignInServiceTest {

    private final InMemoryAccountStore accounts = new InMemoryAccountStore();
    private final InMemoryRefreshTokenStore sessions = new InMemoryRefreshTokenStore();
    private final OneTimeTokens secrets = new OneTimeTokens();
    private final Instant now = Instant.parse("2026-01-01T10:00:00Z");
    private final SignInService signIn = new SignInServiceImpl(accounts, new Fakes.PlainHasher(), sessions, secrets,
            account -> "access-" + account.getId() + "-" + account.getRole(), new Fakes.TwoStrikes(), Duration.ofDays(7),
            Clock.fixed(now, ZoneOffset.UTC), AccountMetrics.noop());

    private Account member(boolean verified) {
        return accounts.save(Account.builder().email("awa@example.com").passwordHash("hashed:Passw0rd!x")
                .firstName("Awa").lastName("D").emailVerified(verified).build());
    }

    @Test
    @DisplayName("right credentials open a session: an access token and a refresh token only the hash of which is kept")
    void opensASession() {
        Account account = member(true);

        Session session = signIn.login(new Credentials(" Awa@Example.com ", "Passw0rd!x"));

        assertThat(session.account().id()).isEqualTo(account.getId());
        assertThat(session.accessToken()).isEqualTo("access-" + account.getId() + "-USER");
        assertThat(sessions.has(secrets.hash(session.refreshToken()))).isTrue();
        assertThat(sessions.has(session.refreshToken())).isFalse();
    }

    @Test
    @DisplayName("a wrong password and an unknown address get the same refusal")
    void refusesQuietly() {
        member(true);

        assertThatThrownBy(() -> signIn.login(new Credentials("awa@example.com", "wrong")))
                .isInstanceOf(BadRequestException.class).hasMessage("Email ou mot de passe incorrect.");
        assertThatThrownBy(() -> signIn.login(new Credentials("nobody@example.com", "Passw0rd!x")))
                .isInstanceOf(BadRequestException.class).hasMessage("Email ou mot de passe incorrect.");
    }

    @Test
    @DisplayName("an unverified address is refused with its own code, only after the password was right")
    void refusesAnUnverifiedAddress() {
        member(false);

        assertThatThrownBy(() -> signIn.login(new Credentials("awa@example.com", "Passw0rd!x")))
                .isInstanceOf(EmailNotVerifiedException.class);
        assertThatThrownBy(() -> signIn.login(new Credentials("awa@example.com", "wrong")))
                .isInstanceOf(BadRequestException.class);
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("a refresh token gives a new pair, and is spent: a minute later it is refused")
    void refreshRotates() {
        member(true);
        MutableClock clock = new MutableClock(now);
        SignInService service = new SignInServiceImpl(accounts, new Fakes.PlainHasher(), sessions, secrets,
                account -> "access-" + account.getId(), new Fakes.TwoStrikes(), Duration.ofDays(7), clock, AccountMetrics.noop());
        Session first = service.login(new Credentials("awa@example.com", "Passw0rd!x"));

        Session second = service.refresh(first.refreshToken());

        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
        clock.advance(Duration.ofSeconds(61));
        assertThatThrownBy(() -> service.refresh(first.refreshToken())).isInstanceOf(UnauthenticatedException.class);
        assertThat(service.refresh(second.refreshToken()).refreshToken()).isNotEqualTo(second.refreshToken());
    }

    @Test
    @DisplayName("requests that carry the same cookie within the minute after its use are all answered, so a page or a second tab does not sign the member out")
    void refreshToleratesParallelRequests() {
        member(true);
        MutableClock clock = new MutableClock(now);
        SignInService service = new SignInServiceImpl(accounts, new Fakes.PlainHasher(), sessions, secrets,
                account -> "access-" + account.getId(), new Fakes.TwoStrikes(), Duration.ofDays(7), clock, AccountMetrics.noop());
        Session first = service.login(new Credentials("awa@example.com", "Passw0rd!x"));

        Session a = service.refresh(first.refreshToken());
        clock.advance(Duration.ofSeconds(3));
        Session b = service.refresh(first.refreshToken());

        assertThat(a.accessToken()).isNotBlank();
        assertThat(b.accessToken()).isNotBlank();
        assertThat(b.refreshToken()).isNotEqualTo(a.refreshToken());
        // The window runs from the first use: reusing the cookie does not keep it alive.
        clock.advance(Duration.ofSeconds(58));
        assertThatThrownBy(() -> service.refresh(first.refreshToken())).isInstanceOf(UnauthenticatedException.class);
    }

    /** A clock the test moves forward by hand. */
    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant start) {
            this.instant = start;
        }

        void advance(Duration by) {
            instant = instant.plus(by);
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Test
    @DisplayName("a refresh sees the role as it is now, not as it was at sign-in")
    void refreshReadsTheCurrentRole() {
        Account account = member(true);
        Session first = signIn.login(new Credentials("awa@example.com", "Passw0rd!x"));
        account.setRole(Role.ADMIN);
        accounts.save(account);

        assertThat(signIn.refresh(first.refreshToken()).accessToken()).endsWith("-ADMIN");
    }

    @Test
    @DisplayName("a missing or unknown refresh token is refused")
    void refusesNoToken() {
        assertThatThrownBy(() -> signIn.refresh(null)).isInstanceOf(UnauthenticatedException.class);
        assertThatThrownBy(() -> signIn.refresh("unknown")).isInstanceOf(UnauthenticatedException.class);
    }

    @Test
    @DisplayName("an expired session cannot be refreshed")
    void refusesAnExpiredSession() {
        member(true);
        Session session = signIn.login(new Credentials("awa@example.com", "Passw0rd!x"));
        SignInService later = new SignInServiceImpl(accounts, new Fakes.PlainHasher(), sessions, secrets,
                account -> "x", new Fakes.TwoStrikes(), Duration.ofDays(7), Clock.fixed(now.plus(Duration.ofDays(8)), ZoneOffset.UTC),
                AccountMetrics.noop());

        assertThatThrownBy(() -> later.refresh(session.refreshToken())).isInstanceOf(UnauthenticatedException.class);
    }

    @Test
    @DisplayName("logging out ends the session, and an unknown token is not an error")
    void logsOut() {
        member(true);
        Session session = signIn.login(new Credentials("awa@example.com", "Passw0rd!x"));

        signIn.logout(session.refreshToken());
        signIn.logout(null);
        signIn.logout("unknown");

        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("repeated wrong passwords for an address block it, even for the right password, whatever the case of the address")
    void throttlesGuessing() {
        member(true);
        Credentials wrong = new Credentials("awa@example.com", "wrong");

        assertThatThrownBy(() -> signIn.login(wrong)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> signIn.login(new Credentials("AWA@example.com", "wrong"))).isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> signIn.login(new Credentials("awa@example.com", "Passw0rd!x")))
                .isInstanceOf(TooManyRequestsException.class);
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("a right password in between forgives the earlier failures, and unknown addresses are throttled too")
    void successForgives() {
        member(true);
        assertThatThrownBy(() -> signIn.login(new Credentials("awa@example.com", "wrong"))).isInstanceOf(BadRequestException.class);
        signIn.login(new Credentials("awa@example.com", "Passw0rd!x"));
        assertThatThrownBy(() -> signIn.login(new Credentials("awa@example.com", "wrong"))).isInstanceOf(BadRequestException.class);
        signIn.login(new Credentials("awa@example.com", "Passw0rd!x"));

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> signIn.login(new Credentials("ghost@example.com", "x"))).isInstanceOf(BadRequestException.class);
        }
        assertThatThrownBy(() -> signIn.login(new Credentials("ghost@example.com", "x"))).isInstanceOf(TooManyRequestsException.class);
    }
}
