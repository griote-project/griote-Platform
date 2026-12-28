package com.grioteproject.platform.member.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.depot.application.PublishedWorks;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.mail.domain.AuthorContactEmail;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.member.domain.model.MemberProfile;
import com.grioteproject.platform.member.domain.port.AuthorContactStore;
import com.grioteproject.platform.member.domain.port.MemberProfileStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public class AuthorServiceImpl implements AuthorService {

    static final int MAX_MESSAGE = 2000;
    static final int MAX_PER_DAY = 3;
    static final Duration WINDOW = Duration.ofDays(1);

    private final AccountDirectory accounts;
    private final MemberProfileStore profiles;
    private final AuthorContactStore contacts;
    private final PublishedWorks works;
    private final Mailer mail;
    private final Clock clock;

    public AuthorServiceImpl(AccountDirectory accounts, MemberProfileStore profiles, AuthorContactStore contacts,
                             PublishedWorks works, Mailer mail, Clock clock) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.contacts = contacts;
        this.works = works;
        this.mail = mail;
        this.clock = clock;
    }

    @Override
    public AuthorView find(Long authorId) {
        AccountSummary author = accounts.find(authorId).orElseThrow(() -> unknown(authorId));
        Set<DepotKind> badges = works.findKindsByOwner(List.of(authorId)).getOrDefault(authorId, Set.of());
        // The role comes with a first thesis only: someone who published papers, or an admin, is an author by their works.
        if (author.role() != Role.AUTHOR && badges.isEmpty()) throw unknown(authorId);
        return new AuthorView(author, profiles.find(authorId).orElseGet(() -> MemberProfile.empty(authorId)), badges);
    }

    @Override
    public void contact(Long senderId, Long authorId, String text) {
        AuthorView author = find(authorId);
        if (senderId.equals(authorId)) throw new BadRequestException("Vous ne pouvez pas vous écrire à vous-même.");
        if (!author.profile().isContactable()) throw new ForbiddenException("Cet auteur ne souhaite pas recevoir de messages.");
        String message = message(text);
        AccountSummary sender = accounts.find(senderId).orElseThrow(() -> new NotFoundException("Utilisateur", "id", senderId));
        Instant now = clock.instant();
        Instant since = now.minus(WINDOW);
        if (contacts.countBetweenSince(senderId, authorId, since) > 0) {
            throw new TooManyRequestsException("Vous avez déjà écrit à cet auteur aujourd'hui : laissez-lui le temps de répondre.");
        }
        if (contacts.countBySenderSince(senderId, since) >= MAX_PER_DAY) {
            throw new TooManyRequestsException("Vous avez atteint le nombre de messages autorisés par jour : réessayez demain.");
        }
        contacts.record(senderId, authorId, now);
        mail.send(new AuthorContactEmail(author.account().email(), author.account().firstName(),
                sender.firstName() + " " + sender.lastName(), sender.email(), message));
    }

    private static NotFoundException unknown(Long authorId) {
        return new NotFoundException("Auteur", "id", authorId);
    }

    private static String message(String text) {
        if (text == null || text.isBlank()) throw new BadRequestException("Le message ne peut pas être vide.");
        String message = text.strip();
        if (message.length() > MAX_MESSAGE) {
            throw new BadRequestException("Un message ne doit pas dépasser " + MAX_MESSAGE + " caractères.");
        }
        return message;
    }
}
