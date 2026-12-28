package com.grioteproject.platform.member.infra.config;

import com.grioteproject.platform.account.application.AccountAdminService;
import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountSettingsService;
import com.grioteproject.platform.depot.application.PublishedWorks;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.member.application.AuthorService;
import com.grioteproject.platform.member.application.AuthorServiceImpl;
import com.grioteproject.platform.member.application.MemberAdminService;
import com.grioteproject.platform.member.application.MemberAdminServiceImpl;
import com.grioteproject.platform.member.application.ProfileService;
import com.grioteproject.platform.member.application.ProfileServiceImpl;
import com.grioteproject.platform.member.domain.port.AuthorContactStore;
import com.grioteproject.platform.member.domain.port.MemberProfileStore;
import com.grioteproject.platform.shared.config.TransactionalServices;
import com.grioteproject.platform.storage.domain.StorageService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class MemberServices {

    private final TransactionalServices transactional;

    public MemberServices(TransactionalServices transactional) {
        this.transactional = transactional;
    }

    @Bean
    ProfileService profileService(AccountDirectory accounts, AccountSettingsService settings,
                                  MemberProfileStore profiles, StorageService storage, Clock clock) {
        return transactional.wrap(ProfileService.class, new ProfileServiceImpl(accounts, settings, profiles, storage, clock));
    }

    @Bean
    MemberAdminService memberAdminService(AccountAdminService accounts, MemberProfileStore profiles, Clock clock) {
        return transactional.wrap(MemberAdminService.class, new MemberAdminServiceImpl(accounts, profiles, clock));
    }

    @Bean
    AuthorService authorService(AccountDirectory accounts, MemberProfileStore profiles, AuthorContactStore contacts,
                                PublishedWorks works, Mailer mail, Clock clock) {
        return transactional.wrap(AuthorService.class, new AuthorServiceImpl(accounts, profiles, contacts, works, mail, clock));
    }
}
