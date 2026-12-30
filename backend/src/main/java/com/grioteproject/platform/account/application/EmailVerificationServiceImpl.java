package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.AccountToken;
import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.model.TokenPurpose;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.AccountTokenStore;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.mail.domain.VerificationEmail;
import com.grioteproject.platform.shared.exception.BadRequestException;

import java.time.Duration;
import java.time.Instant;

public class EmailVerificationServiceImpl implements EmailVerificationService {
    private static final Duration VALIDITY = Duration.ofHours(24);
    private static final Duration COOLDOWN = Duration.ofMinutes(1);
    private static final String INVALID = "Le lien de vérification est invalide ou expiré.";

    private final AccountStore accounts;
    private final AccountTokenStore tokens;
    private final OneTimeTokens oneTimeTokens;
    private final Mailer mail;
    private final AccountMetrics metrics;

    public EmailVerificationServiceImpl(AccountStore accounts, AccountTokenStore tokens,
                                        OneTimeTokens oneTimeTokens, Mailer mail, AccountMetrics metrics) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.oneTimeTokens = oneTimeTokens;
        this.mail = mail;
        this.metrics = metrics;
    }

    @Override
    public void send(AccountSummary account) {
        OneTimeTokens.Issued token = oneTimeTokens.issue();
        tokens.save(AccountToken.builder()
                .accountId(account.id())
                .purpose(TokenPurpose.EMAIL_VERIFICATION)
                .tokenHash(token.hash())
                .expiresAt(Instant.now().plus(VALIDITY))
                .build());
        mail.send(new VerificationEmail(account.email(), account.firstName(), token.raw()));
    }

    @Override
    public void verify(String token) {
        if (token == null || token.isBlank()) throw new BadRequestException(INVALID);
        AccountToken verification = tokens.findByHash(TokenPurpose.EMAIL_VERIFICATION, oneTimeTokens.hash(token))
                .filter(AccountToken::isValid)
                .orElseThrow(() -> new BadRequestException(INVALID));
        Account account = accounts.findById(verification.getAccountId()).orElseThrow(() -> new BadRequestException(INVALID));
        account.setEmailVerified(true);
        account.setUpdatedAt(Instant.now());
        accounts.save(account);
        verification.markUsed();
        tokens.save(verification);
        metrics.verified();
    }

    @Override
    public void resend(String email) {
        accounts.findByEmail(email.trim())
                .filter(account -> !account.isEmailVerified() && !sentRecently(account))
                .ifPresent(account -> send(AccountSummary.of(account)));
    }

    private boolean sentRecently(Account account) {
        return tokens.findLatest(account.getId(), TokenPurpose.EMAIL_VERIFICATION)
                .map(last -> last.getCreatedAt().isAfter(Instant.now().minus(COOLDOWN)))
                .orElse(false);
    }
}
