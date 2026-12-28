package com.grioteproject.platform.member.application;

import com.grioteproject.platform.account.application.AccountDirectoryImpl;
import com.grioteproject.platform.account.application.InMemoryAccountStore;
import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.mail.domain.AuthorContactEmail;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.member.domain.model.MemberProfile;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;
import com.grioteproject.platform.support.MutableClock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class AuthorServiceTest {

    private final InMemoryAccountStore accounts = new InMemoryAccountStore();
    private final InMemoryMemberProfileStore profiles = new InMemoryMemberProfileStore();
    private final InMemoryAuthorContactStore contacts = new InMemoryAuthorContactStore();
    private final Map<Long, Set<DepotKind>> works = new HashMap<>();
    private final Mailer mail = mock(Mailer.class);
    private final MutableClock clock = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
    private final AuthorService service = new AuthorServiceImpl(new AccountDirectoryImpl(accounts), profiles, contacts, owners -> works, mail, clock);

    private final Account author = account("awa@example.com", "Awa", Role.AUTHOR);
    private final Account reader = account("paul@example.com", "Paul", Role.USER);

    private Account account(String email, String firstName, Role role) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName(firstName).lastName("Diop")
                .role(role).emailVerified(true).build());
    }

    @Test
    @DisplayName("the public profile exists only for a verified author, and carries what the profile shows")
    void findsOnlyAuthors() {
        profiles.save(MemberProfile.builder().accountId(author.getId()).bio("Historienne").country("Cameroun").build());

        AuthorView view = service.find(author.getId());

        assertThat(view.account().firstName()).isEqualTo("Awa");
        assertThat(view.profile().getBio()).isEqualTo("Historienne");
        assertThatThrownBy(() -> service.find(reader.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.find(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("someone with a paper online has a page and can be written to, without the author role")
    void anAuthorByTheirWorks() {
        works.put(reader.getId(), Set.of(DepotKind.PUBLICATION));

        assertThat(service.find(reader.getId()).badges()).containsExactly(DepotKind.PUBLICATION);
        service.contact(author.getId(), reader.getId(), "Bravo pour votre article");
        assertThat(contacts.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("a message reaches the author by email with the sender's name and address, and leaves a trace")
    void contacts() {
        service.contact(reader.getId(), author.getId(), "  Bonjour, puis-je vous poser une question ?  ");

        ArgumentCaptor<AuthorContactEmail> sent = ArgumentCaptor.forClass(AuthorContactEmail.class);
        verify(mail).send(sent.capture());
        assertThat(sent.getValue().to()).isEqualTo("awa@example.com");
        assertThat(sent.getValue().senderName()).isEqualTo("Paul Diop");
        assertThat(sent.getValue().senderEmail()).isEqualTo("paul@example.com");
        assertThat(sent.getValue().message()).isEqualTo("Bonjour, puis-je vous poser une question ?");
        assertThat(contacts.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("an author who refuses messages, an empty or huge message, writing to oneself or to a non-author sends nothing")
    void refusals() {
        assertThatThrownBy(() -> service.contact(reader.getId(), author.getId(), " ")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.contact(reader.getId(), author.getId(), "x".repeat(2001))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.contact(author.getId(), author.getId(), "Moi")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.contact(author.getId(), reader.getId(), "Salut")).isInstanceOf(NotFoundException.class);
        profiles.save(MemberProfile.builder().accountId(author.getId()).contactable(false).build());
        assertThatThrownBy(() -> service.contact(reader.getId(), author.getId(), "Salut")).isInstanceOf(ForbiddenException.class);

        verify(mail, never()).send(any());
        assertThat(contacts.count()).isZero();
    }

    @Test
    @DisplayName("one message per author a day, and three authors a day: the limits protect authors from harassment")
    void limits() {
        Account second = account("b@example.com", "Bea", Role.AUTHOR);
        Account third = account("c@example.com", "Cyr", Role.AUTHOR);
        Account fourth = account("d@example.com", "Dan", Role.AUTHOR);
        service.contact(reader.getId(), author.getId(), "Un");

        assertThatThrownBy(() -> service.contact(reader.getId(), author.getId(), "Deux")).isInstanceOf(TooManyRequestsException.class);
        service.contact(reader.getId(), second.getId(), "Un");
        service.contact(reader.getId(), third.getId(), "Un");
        assertThatThrownBy(() -> service.contact(reader.getId(), fourth.getId(), "Un")).isInstanceOf(TooManyRequestsException.class);

        clock.advance(Duration.ofDays(1).plusSeconds(1));
        service.contact(reader.getId(), author.getId(), "Le lendemain");
        assertThat(contacts.count()).isEqualTo(4);
    }
}
