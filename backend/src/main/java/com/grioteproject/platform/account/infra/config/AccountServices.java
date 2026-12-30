package com.grioteproject.platform.account.infra.config;

import com.grioteproject.platform.account.application.AccountAdminService;
import com.grioteproject.platform.account.application.AccountAdminServiceImpl;
import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountDirectoryImpl;
import com.grioteproject.platform.account.application.AuthorRecognition;
import com.grioteproject.platform.account.application.AuthorRecognitionImpl;
import com.grioteproject.platform.account.application.AccountSettingsService;
import com.grioteproject.platform.account.application.AccountSettingsServiceImpl;
import com.grioteproject.platform.account.application.EmailVerificationService;
import com.grioteproject.platform.account.application.EmailVerificationServiceImpl;
import com.grioteproject.platform.account.application.PasswordResetService;
import com.grioteproject.platform.account.application.PasswordResetServiceImpl;
import com.grioteproject.platform.account.application.SignInService;
import com.grioteproject.platform.account.application.SignInServiceImpl;
import com.grioteproject.platform.account.application.SignUpService;
import com.grioteproject.platform.account.application.SignUpServiceImpl;
import com.grioteproject.platform.account.domain.model.OneTimeTokens;
import com.grioteproject.platform.account.domain.port.AccessTokens;
import com.grioteproject.platform.account.domain.port.AccountEvents;
import com.grioteproject.platform.account.domain.port.AccountMetrics;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.account.domain.port.AccountTokenStore;
import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.account.domain.port.PasswordHasher;
import com.grioteproject.platform.account.domain.port.RefreshTokenStore;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.shared.config.TransactionalServices;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/** Builds the account use cases out of their ports and puts each one inside its transaction. */
@Configuration
public class AccountServices {

    private final TransactionalServices transactional;

    public AccountServices(TransactionalServices transactional) {
        this.transactional = transactional;
    }

    @Bean
    OneTimeTokens oneTimeTokens() {
        return new OneTimeTokens();
    }

    @Bean
    EmailVerificationService emailVerificationService(AccountStore accounts, AccountTokenStore tokens,
                                                      OneTimeTokens oneTimeTokens, Mailer mail, AccountMetrics metrics) {
        return transactional.wrap(EmailVerificationService.class,
                new EmailVerificationServiceImpl(accounts, tokens, oneTimeTokens, mail, metrics));
    }

    @Bean
    SignUpService signUpService(AccountStore accounts, PasswordHasher passwords,
                                EmailVerificationService verification, AccountEvents events, AccountMetrics metrics) {
        return transactional.wrap(SignUpService.class,
                new SignUpServiceImpl(accounts, passwords, verification, events, metrics));
    }

    @Bean
    SignInService signInService(AccountStore accounts, PasswordHasher passwords, RefreshTokenStore sessions,
                                OneTimeTokens oneTimeTokens, AccessTokens accessTokens, AttemptThrottle throttle,
                                Clock clock, @Value("${app.jwt.refresh-ttl:P30D}") Duration refreshTtl,
                                AccountMetrics metrics) {
        return transactional.wrap(SignInService.class,
                new SignInServiceImpl(accounts, passwords, sessions, oneTimeTokens, accessTokens, throttle, refreshTtl,
                        clock, metrics));
    }

    @Bean
    PasswordResetService passwordResetService(AccountStore accounts, AccountTokenStore tokens, RefreshTokenStore sessions,
                                              OneTimeTokens oneTimeTokens, PasswordHasher passwords, Mailer mail) {
        return transactional.wrap(PasswordResetService.class,
                new PasswordResetServiceImpl(accounts, tokens, sessions, oneTimeTokens, passwords, mail));
    }

    @Bean
    AccountSettingsService accountSettingsService(AccountStore accounts, PasswordHasher passwords,
                                                  RefreshTokenStore sessions, AccountEvents events) {
        return transactional.wrap(AccountSettingsService.class,
                new AccountSettingsServiceImpl(accounts, passwords, sessions, events));
    }

    @Bean
    AccountAdminService accountAdminService(AccountStore accounts, PasswordHasher passwords,
                                            RefreshTokenStore sessions, AccountEvents events) {
        return transactional.wrap(AccountAdminService.class,
                new AccountAdminServiceImpl(accounts, passwords, sessions, events));
    }

    @Bean
    AccountDirectory accountDirectory(AccountStore accounts) {
        return transactional.wrap(AccountDirectory.class, new AccountDirectoryImpl(accounts));
    }

    @Bean
    AuthorRecognition authorRecognition(AccountStore accounts) {
        return transactional.wrap(AuthorRecognition.class, new AuthorRecognitionImpl(accounts));
    }
}
