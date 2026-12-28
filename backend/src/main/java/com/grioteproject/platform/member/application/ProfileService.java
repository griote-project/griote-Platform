package com.grioteproject.platform.member.application;

import com.grioteproject.platform.account.domain.model.ProfileSeed;
import com.grioteproject.platform.member.domain.model.ProfileChanges;
import com.grioteproject.platform.storage.domain.Upload;

/** A member's own profile. */
public interface ProfileService {

    MemberView find(Long accountId);

    /** Names and profile details together; a refused value changes nothing. */
    MemberView update(Long accountId, String firstName, String lastName, ProfileChanges changes);

    /** Replaces the picture; the previous file is removed from storage. */
    MemberView setPicture(Long accountId, Upload picture);

    MemberView removePicture(Long accountId);

    /** Lets readers write to this member through the platform, or stops them. */
    MemberView allowContact(Long accountId, boolean allowed);

    /** Puts the address of this member on their public page, or takes it off. */
    MemberView showEmail(Long accountId, boolean shown);

    /** Opens the profile of a new account from what it gave at sign-up. */
    void open(Long accountId, ProfileSeed seed);

    /** Removes the picture file of an account that is going away; the profile row goes with the account. */
    void discardPicture(Long accountId);
}
