package com.grioteproject.platform.member.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountDirectoryImpl;
import com.grioteproject.platform.account.application.AccountSettingsService;
import com.grioteproject.platform.account.application.InMemoryAccountStore;
import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.ProfileSeed;
import com.grioteproject.platform.member.domain.model.ProfileChanges;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.storage.domain.Upload;
import com.grioteproject.platform.support.InMemoryStorage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ProfileServiceTest {

    private final InMemoryAccountStore accounts = new InMemoryAccountStore();
    private final InMemoryMemberProfileStore profiles = new InMemoryMemberProfileStore();
    private final InMemoryStorage storage = new InMemoryStorage();
    private final AccountSettingsService settings = mock(AccountSettingsService.class);
    private final AccountDirectory directory = new AccountDirectoryImpl(accounts);
    private final ProfileService service = new ProfileServiceImpl(directory, settings, profiles, storage,
            Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC));

    private Long member() {
        return accounts.save(Account.builder().email("awa@example.com").passwordHash("x").firstName("Awa").lastName("D").build()).getId();
    }

    private Upload image(int bytes) {
        return new Upload("photo.png", "image/png", new byte[bytes]);
    }

    @Test
    @DisplayName("an account without a profile row has an empty profile")
    void emptyProfile() {
        Long id = member();

        MemberView view = service.find(id);

        assertThat(view.account().email()).isEqualTo("awa@example.com");
        assertThat(view.profile().getBio()).isNull();
        assertThatThrownBy(() -> service.find(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("sign-up opens the profile with the details given")
    void opensFromTheSeed() {
        Long id = member();

        service.open(id, new ProfileSeed("Cameroun", LocalDate.of(1995, 4, 2), "Bio", null, null, null));

        assertThat(profiles.stored(id).getCountry()).isEqualTo("Cameroun");
        assertThat(profiles.stored(id).getDateOfBirth()).isEqualTo(LocalDate.of(1995, 4, 2));
    }

    @Test
    @DisplayName("an update saves the profile and renames the account")
    void updates() {
        Long id = member();

        MemberView view = service.update(id, "Awa2", null, new ProfileChanges("New bio", null, null, null, null, "Sénégal"));

        assertThat(profiles.stored(id).getBio()).isEqualTo("New bio");
        assertThat(view.profile().getCountry()).isEqualTo("Sénégal");
        verify(settings).rename(id, "Awa2", null);
    }

    @Test
    @DisplayName("a refused value renames nobody and saves nothing")
    void refusesAtomically() {
        Long id = member();

        assertThatThrownBy(() -> service.update(id, "Awa2", null, new ProfileChanges(null, null, "nope", null, null, null)))
                .isInstanceOf(BadRequestException.class);

        verify(settings, never()).rename(any(), any(), any());
        assertThat(profiles.find(id)).isEmpty();
    }

    @Test
    @DisplayName("a new picture replaces the old file in storage")
    void replacesThePicture() {
        Long id = member();
        service.setPicture(id, image(10));
        String first = profiles.stored(id).getPictureKey();

        service.setPicture(id, image(20));

        assertThat(storage.count()).isEqualTo(1);
        assertThat(storage.has(first)).isFalse();
        assertThat(storage.has(profiles.stored(id).getPictureKey())).isTrue();
    }

    @Test
    @DisplayName("only an image up to 5 MB is accepted as a picture")
    void checksThePicture() {
        Long id = member();

        assertThatThrownBy(() -> service.setPicture(id, new Upload("a.pdf", "application/pdf", new byte[10])))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.setPicture(id, image(5 * 1024 * 1024 + 1))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.setPicture(id, null)).isInstanceOf(BadRequestException.class);
        assertThat(storage.count()).isZero();
    }

    @Test
    @DisplayName("removing the picture deletes its file")
    void removesThePicture() {
        Long id = member();
        service.setPicture(id, image(10));

        MemberView view = service.removePicture(id);

        assertThat(view.profile().getPictureKey()).isNull();
        assertThat(storage.count()).isZero();
    }

    @Test
    @DisplayName("an account going away takes its picture file with it")
    void discardsThePicture() {
        Long id = member();
        service.setPicture(id, image(10));

        service.discardPicture(id);
        service.discardPicture(99L);

        assertThat(storage.count()).isZero();
    }

    @Test
    @DisplayName("a member turns contact through the platform off and on again; a new profile is open to contact")
    void contactPreference() {
        Long id = member();
        assertThat(service.find(id).profile().isContactable()).isTrue();

        assertThat(service.allowContact(id, false).profile().isContactable()).isFalse();
        assertThat(profiles.stored(id).isContactable()).isFalse();
        assertThat(service.allowContact(id, true).profile().isContactable()).isTrue();
        assertThatThrownBy(() -> service.allowContact(99L, false)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("an address stays hidden until the member shows it, and can be hidden again")
    void emailVisibility() {
        Long id = member();
        assertThat(service.find(id).profile().isEmailPublic()).isFalse();

        service.showEmail(id, true);
        assertThat(profiles.stored(id).isEmailPublic()).isTrue();
        assertThat(service.showEmail(id, false).profile().isEmailPublic()).isFalse();
        assertThatThrownBy(() -> service.showEmail(99L, true)).isInstanceOf(NotFoundException.class);
    }
}
