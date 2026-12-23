package com.grioteproject.platform.account.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.RefreshSession;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.RefreshTokenStore;
import com.grioteproject.platform.support.PostgresIT;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class JdbcRefreshTokenStoreIT extends PostgresIT {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Autowired
    private RefreshTokenStore sessions;
    @Autowired
    private AccountStore accounts;
    @Autowired
    private JdbcClient jdbc;

    private Long account(String email) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName("A").lastName("B").build()).getId();
    }

    private long rows() {
        return jdbc.sql("SELECT count(*) FROM refresh_tokens").query(Long.class).single();
    }

    private static final Duration WINDOW = Duration.ofSeconds(60);

    @Test
    @DisplayName("a session answers again within the reuse window of its first use, then no more and its row is swept")
    void consumeWithinTheWindowOnly() {
        Long id = account("awa@example.com");
        sessions.save(new RefreshSession(id, "h1", NOW.plus(Duration.ofDays(7))));

        assertThat(sessions.consume("h1", NOW, WINDOW)).contains(id);
        assertThat(sessions.consume("h1", NOW.plusSeconds(30), WINDOW)).contains(id);
        assertThat(sessions.consume("h1", NOW.plusSeconds(61), WINDOW)).isEmpty();
        assertThat(rows()).isZero();
    }

    @Test
    @DisplayName("the window runs from the first use, and an unused session is untouched by the sweep")
    void windowStartsAtTheFirstUse() {
        Long id = account("awa@example.com");
        sessions.save(new RefreshSession(id, "used", NOW.plus(Duration.ofDays(7))));
        sessions.save(new RefreshSession(id, "idle", NOW.plus(Duration.ofDays(7))));

        sessions.consume("used", NOW, WINDOW);
        sessions.consume("used", NOW.plusSeconds(50), WINDOW);

        assertThat(sessions.consume("used", NOW.plusSeconds(70), WINDOW)).isEmpty();
        assertThat(sessions.consume("idle", NOW.plusSeconds(70), WINDOW)).contains(id);
    }

    @Test
    @DisplayName("an expired session is refused, and stale rows are swept")
    void expired() {
        Long id = account("awa@example.com");
        sessions.save(new RefreshSession(id, "old", NOW.minusSeconds(1)));
        sessions.save(new RefreshSession(id, "live", NOW.plusSeconds(60)));

        assertThat(sessions.consume("old", NOW, WINDOW)).isEmpty();

        assertThat(rows()).isEqualTo(1);
    }

    @Test
    @DisplayName("revoking one session leaves the others, revoking all clears the account")
    void revoke() {
        Long awa = account("awa@example.com");
        Long kofi = account("kofi@example.com");
        sessions.save(new RefreshSession(awa, "a1", NOW.plusSeconds(60)));
        sessions.save(new RefreshSession(awa, "a2", NOW.plusSeconds(60)));
        sessions.save(new RefreshSession(kofi, "k1", NOW.plusSeconds(60)));

        sessions.revoke("a1");
        assertThat(rows()).isEqualTo(2);

        sessions.revokeAll(awa);
        assertThat(rows()).isEqualTo(1);
        assertThat(sessions.consume("k1", NOW, WINDOW)).contains(kofi);
    }

    @Test
    @DisplayName("deleting an account removes its sessions")
    void cascade() {
        Long id = account("awa@example.com");
        sessions.save(new RefreshSession(id, "h1", NOW.plusSeconds(60)));

        accounts.delete(id);

        assertThat(rows()).isZero();
    }
}
