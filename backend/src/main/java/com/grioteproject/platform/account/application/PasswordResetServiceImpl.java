package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.AccountToken;
import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.model.TokenPurpose;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.AccountTokenStore;
import com.grioteproject.platform.account.domain.port.PasswordHasher;
import com.grioteproject.platform.account.domain.port.RefreshTokenStore;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.mail.domain.PasswordResetEmail;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.util.PasswordPolicy;

import java.time.Duration;
import java.time.Instant;

public class PasswordResetServiceImpl implements PasswordResetService {
    private static final Duration VALIDITY = Duration.ofMinutes(30);
    private static final Duration COOLDOWN = Duration.ofMinutes(2);
    private static final String INVALID = "Le lien de réinitialisation est invalide ou expiré.";

    private final AccountStore accounts;
    private final AccountTokenStore tokens;
    private final RefreshTokenStore sessions;
    private final OneTimeTokens oneTimeTokens;
    private final PasswordHasher passwords;
    private final Mailer mail;

    public PasswordResetServiceImpl(AccountStore accounts, AccountTokenStore tokens, RefreshTokenStore sessions,
                                    OneTimeTokens oneTimeTokens, PasswordHasher passwords, Mailer mail) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.sessions = sessions;
        this.oneTimeTokens = oneTimeTokens;
        this.passwords = passwords;
        this.mail = mail;
    }

    @Override
    public void request(String email) {
        accounts.findByEmail(email.trim()).ifPresent(account -> {
            // Silent, like an unknown address: nobody can fill a member's inbox from the form.
            if (justSent(account)) return;
            OneTimeTokens.Issued token = oneTimeTokens.issue();
            // Only the newest email opens the account.
            tokens.revokeAll(account.getId(), TokenPurpose.PASSWORD_RESET);
            tokens.save(AccountToken.builder()
                    .accountId(account.getId())
                    .purpose(TokenPurpose.PASSWORD_RESET)
                    .tokenHash(token.hash())
                    .expiresAt(Instant.now().plus(VALIDITY))
                    .build());
            mail.send(new PasswordResetEmail(account.getEmail(), token.raw()));
        });
    }

    private boolean justSent(Account account) {
        return tokens.findLatest(account.getId(), TokenPurpose.PASSWORD_RESET)
                .filter(latest -> latest.getCreatedAt().isAfter(Instant.now().minus(COOLDOWN)))
                .isPresent();
    }

    @Override
    public void reset(String token, String newPassword) {
        if (token == null || token.isBlank()) throw new BadRequestException(INVALID);
        PasswordPolicy.require(newPassword);
        AccountToken reset = tokens.findByHash(TokenPurpose.PASSWORD_RESET, oneTimeTokens.hash(token))
                .filter(AccountToken::isValid)
                .orElseThrow(() -> new BadRequestException(INVALID));
        Account account = accounts.findById(reset.getAccountId()).orElseThrow(() -> new BadRequestException(INVALID));
        account.setPasswordHash(passwords.hash(newPassword));
        account.setUpdatedAt(Instant.now());
        accounts.save(account);
        reset.markUsed();
        tokens.save(reset);
        sessions.revokeAll(account.getId());
    }
}
