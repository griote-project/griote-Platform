package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.AccountToken;
import com.grioteproject.platform.account.domain.model.TokenPurpose;
import com.grioteproject.platform.account.domain.port.AccountTokenStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Keeps copies, like a database: marking a token used without saving it leaves it redeemable. */
public class InMemoryAccountTokenStore implements AccountTokenStore {

    private final List<AccountToken> rows = new ArrayList<>();
    private final AtomicLong ids = new AtomicLong(1);

    public List<AccountToken> all() {
        return rows.stream().map(token -> token.toBuilder().build()).toList();
    }

    @Override
    public Optional<AccountToken> findByHash(TokenPurpose purpose, String tokenHash) {
        return rows.stream().filter(token -> token.getPurpose() == purpose && token.getTokenHash().equals(tokenHash))
                .findFirst().map(token -> token.toBuilder().build());
    }

    @Override
    public Optional<AccountToken> findLatest(Long accountId, TokenPurpose purpose) {
        return rows.stream().filter(token -> token.getAccountId().equals(accountId) && token.getPurpose() == purpose)
                .max(Comparator.comparing(AccountToken::getCreatedAt).thenComparing(AccountToken::getId))
                .map(token -> token.toBuilder().build());
    }

    @Override
    public void revokeAll(Long accountId, TokenPurpose purpose) {
        rows.stream().filter(token -> token.getAccountId().equals(accountId) && token.getPurpose() == purpose
                && token.getUsedAt() == null).forEach(AccountToken::markUsed);
    }

    @Override
    public AccountToken save(AccountToken token) {
        AccountToken row = token.toBuilder().build();
        if (row.getId() == null) {
            row.setId(ids.getAndIncrement());
            rows.add(row);
        } else {
            rows.replaceAll(existing -> existing.getId().equals(row.getId()) ? row : existing);
        }
        return row.toBuilder().build();
    }
}
