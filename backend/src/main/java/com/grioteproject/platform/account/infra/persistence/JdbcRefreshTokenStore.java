package com.grioteproject.platform.account.infra.persistence;

import com.grioteproject.platform.account.domain.model.RefreshSession;
import com.grioteproject.platform.account.domain.port.RefreshTokenStore;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;

@Component
class JdbcRefreshTokenStore implements RefreshTokenStore {

    private final JdbcClient jdbc;

    JdbcRefreshTokenStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(RefreshSession session) {
        jdbc.sql("INSERT INTO refresh_tokens (account_id, token_hash, expires_at) VALUES (:account, :hash, :expiresAt)")
                .param("account", session.accountId())
                .param("hash", session.tokenHash())
                .param("expiresAt", at(session.expiresAt()))
                .update();
    }

    @Override
    public Optional<Long> consume(String tokenHash, Instant now, Duration reuseWindow) {
        Instant reusableSince = now.minus(reuseWindow);
        // One statement, and the first use is the one that counts: the window runs from it, not from the last reuse.
        Optional<Long> accountId = jdbc.sql("""
                UPDATE refresh_tokens SET consumed_at = COALESCE(consumed_at, :now)
                WHERE token_hash = :hash AND expires_at > :now AND (consumed_at IS NULL OR consumed_at > :reusableSince)
                RETURNING account_id""")
                .param("hash", tokenHash).param("now", at(now)).param("reusableSince", at(reusableSince))
                .query(Long.class).optional();
        // Stale rows would otherwise stay for ever: a refresh is the one moment this table is touched anyway.
        jdbc.sql("DELETE FROM refresh_tokens WHERE expires_at <= :now OR consumed_at <= :reusableSince")
                .param("now", at(now)).param("reusableSince", at(reusableSince)).update();
        return accountId;
    }

    @Override
    public void revoke(String tokenHash) {
        jdbc.sql("DELETE FROM refresh_tokens WHERE token_hash = :hash").param("hash", tokenHash).update();
    }

    @Override
    public void revokeAll(Long accountId) {
        jdbc.sql("DELETE FROM refresh_tokens WHERE account_id = :account").param("account", accountId).update();
    }
}
