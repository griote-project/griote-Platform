package com.grioteproject.platform.account.domain.port;

import com.grioteproject.platform.account.domain.model.RefreshSession;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenStore {

    void save(RefreshSession session);

    /**
     * Returns whose session this is and marks it as used, in one statement. A refresh token works once, so a
     * copied cookie cannot be replayed later; only during {@code reuseWindow} after its first use does it still
     * answer, because the browser's other requests and tabs send the same cookie before the new one reaches them.
     * Expired sessions are never returned.
     */
    Optional<Long> consume(String tokenHash, Instant now, Duration reuseWindow);

    void revoke(String tokenHash);

    /** Signs the account out everywhere: after a password change, a reset or a role change. */
    void revokeAll(Long accountId);
}
