package com.grioteproject.platform.account.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.AccountToken;
import com.grioteproject.platform.account.domain.model.TokenPurpose;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.AccountTokenStore;
import com.grioteproject.platform.support.PostgresIT;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class JdbcAccountTokenStoreIT extends PostgresIT {

    @Autowired
    private AccountTokenStore tokens;
    @Autowired
    private AccountStore accounts;

    private Long account() {
        return accounts.save(Account.builder().email("awa@example.com").passwordHash("x").firstName("A").lastName("B").build()).getId();
    }

    private AccountToken token(Long accountId, TokenPurpose purpose, String hash, Instant createdAt) {
        return tokens.save(AccountToken.builder().accountId(accountId).purpose(purpose).tokenHash(hash)
                .expiresAt(Instant.now().plusSeconds(600)).createdAt(createdAt).build());
    }

    @Test
    @DisplayName("a token is found by its hash and purpose only")
    void findByHash() {
        Long id = account();
        token(id, TokenPurpose.PASSWORD_RESET, "h1", Instant.now());

        assertThat(tokens.findByHash(TokenPurpose.PASSWORD_RESET, "h1")).isPresent();
        assertThat(tokens.findByHash(TokenPurpose.EMAIL_VERIFICATION, "h1")).isEmpty();
        assertThat(tokens.findByHash(TokenPurpose.PASSWORD_RESET, "h2")).isEmpty();
    }

    @Test
    @DisplayName("using a token is recorded and nothing else about it changes")
    void markUsed() {
        Long id = account();
        AccountToken saved = token(id, TokenPurpose.EMAIL_VERIFICATION, "h1", Instant.now());

        saved.markUsed();
        tokens.save(saved);

        AccountToken read = tokens.findByHash(TokenPurpose.EMAIL_VERIFICATION, "h1").orElseThrow();
        assertThat(read.getUsedAt()).isNotNull();
        assertThat(read.isValid()).isFalse();
        assertThat(read.getAccountId()).isEqualTo(id);
    }

    @Test
    @DisplayName("revoking uses up the waiting links of one kind only")
    void revokeAll() {
        Long id = account();
        token(id, TokenPurpose.PASSWORD_RESET, "h1", Instant.now());
        token(id, TokenPurpose.EMAIL_VERIFICATION, "h2", Instant.now());

        tokens.revokeAll(id, TokenPurpose.PASSWORD_RESET);

        assertThat(tokens.findByHash(TokenPurpose.PASSWORD_RESET, "h1").orElseThrow().isValid()).isFalse();
        assertThat(tokens.findByHash(TokenPurpose.EMAIL_VERIFICATION, "h2").orElseThrow().isValid()).isTrue();
    }

    @Test
    @DisplayName("the latest token of a kind is the most recently created one")
    void findLatest() {
        Long id = account();
        token(id, TokenPurpose.EMAIL_VERIFICATION, "old", Instant.now().minusSeconds(120));
        token(id, TokenPurpose.EMAIL_VERIFICATION, "new", Instant.now());
        token(id, TokenPurpose.PASSWORD_RESET, "other", Instant.now().plusSeconds(5));

        assertThat(tokens.findLatest(id, TokenPurpose.EMAIL_VERIFICATION)).get()
                .extracting(AccountToken::getTokenHash).isEqualTo("new");
    }
}
