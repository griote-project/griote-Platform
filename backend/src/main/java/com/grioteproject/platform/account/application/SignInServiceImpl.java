package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.model.RefreshSession;
import com.grioteproject.platform.account.domain.port.AccessTokens;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.account.domain.port.PasswordHasher;
import com.grioteproject.platform.account.domain.port.RefreshTokenStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.EmailNotVerifiedException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;
import com.grioteproject.platform.shared.exception.UnauthenticatedException;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;

public class SignInServiceImpl implements SignInService {

    /** Parallel requests and tabs of one browser all carry the cookie that the first of them is rotating. */
    static final Duration REFRESH_REUSE_WINDOW = Duration.ofSeconds(60);

    private final AccountStore accounts;
    private final PasswordHasher passwords;
    private final RefreshTokenStore sessions;
    private final OneTimeTokens secrets;
    private final AccessTokens accessTokens;
    private final AttemptThrottle throttle;
    private final Duration refreshTtl;
    private final Clock clock;
    private final AccountMetrics metrics;
    private final String nobodysHash;

    public SignInServiceImpl(AccountStore accounts, PasswordHasher passwords, RefreshTokenStore sessions,
                             OneTimeTokens secrets, AccessTokens accessTokens, AttemptThrottle throttle, Duration refreshTtl,
                             Clock clock, AccountMetrics metrics) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.sessions = sessions;
        this.secrets = secrets;
        this.accessTokens = accessTokens;
        this.throttle = throttle;
        this.refreshTtl = refreshTtl;
        this.clock = clock;
        this.metrics = metrics;
        this.nobodysHash = passwords.hash(secrets.issue().raw());
    }

    @Override
    public Session login(Credentials credentials) {
        String email = credentials.email().trim();
        String key = email.toLowerCase(Locale.ROOT);
        if (throttle.blocked(key, clock.instant())) {
            metrics.loginFailed();
            throw new TooManyRequestsException("Trop de tentatives de connexion : réessayez dans quelques minutes.");
        }
        Account account = accounts.findByEmail(email).orElse(null);
        // An unknown address costs a comparison too, so the response time does not tell which addresses exist.
        boolean matches = passwords.matches(credentials.password(),
                account == null ? nobodysHash : account.getPasswordHash());
        if (account == null || !matches) {
            throttle.record(key, clock.instant());
            metrics.loginFailed();
            throw new BadRequestException("Email ou mot de passe incorrect.");
        }
        throttle.forgive(key);
        // Only once the password is right, so the message never confirms an address to a stranger.
        if (!account.isEmailVerified()) {
            metrics.loginFailed();
            throw new EmailNotVerifiedException("Votre email n'est pas encore vérifié.");
        }
        Session session = open(account);
        metrics.loginSucceeded();
        return session;
    }

    @Override
    public Session refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new UnauthenticatedException("Aucune session ouverte.");
        }
        Long accountId = sessions.consume(secrets.hash(refreshToken), clock.instant(), REFRESH_REUSE_WINDOW)
                .orElseThrow(() -> new UnauthenticatedException("Votre session a expiré, reconnectez-vous."));
        Account account = accounts.findById(accountId)
                .orElseThrow(() -> new UnauthenticatedException("Votre session a expiré, reconnectez-vous."));
        return open(account);
    }

    @Override
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) sessions.revoke(secrets.hash(refreshToken));
    }

    private Session open(Account account) {
        OneTimeTokens.Issued refresh = secrets.issue();
        sessions.save(new RefreshSession(account.getId(), refresh.hash(), clock.instant().plus(refreshTtl)));
        return new Session(AccountSummary.of(account), accessTokens.issue(account), refresh.raw());
    }
}
