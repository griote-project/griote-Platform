package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.AccountRegistered;
import com.grioteproject.platform.account.domain.model.ProfileSeed;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.account.domain.port.AccountEvents;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.PasswordHasher;
import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.util.PasswordPolicy;

import java.time.Instant;

public class SignUpServiceImpl implements SignUpService {
    private final AccountStore accounts;
    private final PasswordHasher passwords;
    private final EmailVerificationService verification;
    private final AccountEvents events;
    private final AccountMetrics metrics;

    public SignUpServiceImpl(AccountStore accounts, PasswordHasher passwords,
                             EmailVerificationService verification, AccountEvents events, AccountMetrics metrics) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.verification = verification;
        this.events = events;
        this.metrics = metrics;
    }

    @Override
    public AccountSummary register(Registration registration) {
        PasswordPolicy.require(registration.password());
        String email = registration.email().trim().toLowerCase();
        if (accounts.findByEmail(email).isPresent()) {
            throw new ConflictException("Un compte existe déjà avec cette adresse email.");
        }
        AccountSummary saved = AccountSummary.of(accounts.save(Account.builder()
                .email(email)
                .passwordHash(passwords.hash(registration.password()))
                .firstName(registration.firstName().trim())
                .lastName(registration.lastName().trim())
                .role(Role.USER)
                // The form cannot be sent without accepting them.
                .termsAcceptedAt(Instant.now())
                .build()));
        ProfileSeed profile = registration.profile() == null ? ProfileSeed.empty() : registration.profile();
        // Before the email goes out: a listener refusing the profile undoes the whole sign-up.
        events.registered(new AccountRegistered(saved.id(), profile));
        verification.send(saved);
        metrics.registered();
        return saved;
    }
}
