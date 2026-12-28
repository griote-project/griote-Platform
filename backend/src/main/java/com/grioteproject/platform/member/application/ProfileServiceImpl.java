package com.grioteproject.platform.member.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountSettingsService;
import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.ProfileSeed;
import com.grioteproject.platform.member.domain.model.MemberProfile;
import com.grioteproject.platform.member.domain.model.ProfileChanges;
import com.grioteproject.platform.member.domain.port.MemberProfileStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.Upload;

import java.time.Clock;
import java.time.LocalDate;

public class ProfileServiceImpl implements ProfileService {
    private static final int MAX_PICTURE_BYTES = 5 * 1024 * 1024;

    private final AccountDirectory accounts;
    private final AccountSettingsService settings;
    private final MemberProfileStore profiles;
    private final StorageService storage;
    private final Clock clock;

    public ProfileServiceImpl(AccountDirectory accounts, AccountSettingsService settings, MemberProfileStore profiles,
                              StorageService storage, Clock clock) {
        this.accounts = accounts;
        this.settings = settings;
        this.profiles = profiles;
        this.storage = storage;
        this.clock = clock;
    }

    @Override
    public MemberView find(Long accountId) {
        return view(accountId, profiles.find(accountId).orElseGet(() -> MemberProfile.empty(accountId)));
    }

    @Override
    public MemberView update(Long accountId, String firstName, String lastName, ProfileChanges changes) {
        require(accountId);
        MemberProfile profile = profiles.find(accountId).orElseGet(() -> MemberProfile.empty(accountId));
        // The profile first: it validates everything, so a refused value leaves the names untouched too.
        profile.apply(changes, LocalDate.now(clock));
        settings.rename(accountId, firstName, lastName);
        return view(accountId, profiles.save(profile));
    }

    @Override
    public MemberView setPicture(Long accountId, Upload picture) {
        require(accountId);
        if (picture == null || picture.isEmpty()) throw new BadRequestException("Fichier manquant.");
        if (picture.contentType() == null || !picture.contentType().startsWith("image/")) {
            throw new BadRequestException("La photo de profil doit être une image (jpg, png, webp, …).");
        }
        if (picture.content().length > MAX_PICTURE_BYTES) {
            throw new BadRequestException("La photo de profil ne doit pas dépasser 5 Mo.");
        }
        MemberProfile profile = profiles.find(accountId).orElseGet(() -> MemberProfile.empty(accountId));
        String previous = profile.getPictureKey();
        profile.setPictureKey(storage.store(picture.originalName(), picture.content(), picture.contentType()));
        MemberProfile saved = profiles.save(profile);
        if (previous != null) storage.delete(previous);
        return view(accountId, saved);
    }

    @Override
    public MemberView removePicture(Long accountId) {
        require(accountId);
        MemberProfile profile = profiles.find(accountId).orElseGet(() -> MemberProfile.empty(accountId));
        String previous = profile.getPictureKey();
        profile.setPictureKey(null);
        MemberProfile saved = profiles.save(profile);
        if (previous != null) storage.delete(previous);
        return view(accountId, saved);
    }

    @Override
    public MemberView allowContact(Long accountId, boolean allowed) {
        require(accountId);
        MemberProfile profile = profiles.find(accountId).orElseGet(() -> MemberProfile.empty(accountId));
        profile.setContactable(allowed);
        return view(accountId, profiles.save(profile));
    }

    @Override
    public MemberView showEmail(Long accountId, boolean shown) {
        require(accountId);
        MemberProfile profile = profiles.find(accountId).orElseGet(() -> MemberProfile.empty(accountId));
        profile.setEmailPublic(shown);
        return view(accountId, profiles.save(profile));
    }

    @Override
    public void open(Long accountId, ProfileSeed seed) {
        MemberProfile profile = MemberProfile.empty(accountId);
        profile.apply(new ProfileChanges(seed.bio(), seed.dateOfBirth(), seed.linkedinUrl(), seed.githubUrl(),
                seed.websiteUrl(), seed.country()), LocalDate.now(clock));
        profiles.save(profile);
    }

    @Override
    public void discardPicture(Long accountId) {
        profiles.find(accountId).map(MemberProfile::getPictureKey).ifPresent(storage::delete);
    }

    private AccountSummary require(Long accountId) {
        return accounts.find(accountId).orElseThrow(() -> new NotFoundException("Utilisateur", "id", accountId));
    }

    private MemberView view(Long accountId, MemberProfile profile) {
        return new MemberView(require(accountId), profile);
    }
}
