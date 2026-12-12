package com.grioteproject.platform.account.domain.port;

import com.grioteproject.platform.account.domain.model.AccountToken;
import com.grioteproject.platform.account.domain.model.TokenPurpose;

import java.util.Optional;

public interface AccountTokenStore {

    Optional<AccountToken> findByHash(TokenPurpose purpose, String tokenHash);

    /** The latest link of this kind sent to the account, if any. */
    Optional<AccountToken> findLatest(Long accountId, TokenPurpose purpose);

    AccountToken save(AccountToken token);

    /** Makes every link of this kind still waiting for the account unredeemable. */
    void revokeAll(Long accountId, TokenPurpose purpose);
}
