package com.grioteproject.platform.member.api;

import com.grioteproject.platform.member.api.dto.ContactPreferenceRequest;
import com.grioteproject.platform.member.api.dto.EmailVisibilityRequest;
import com.grioteproject.platform.member.api.dto.MemberPictureResponse;
import com.grioteproject.platform.member.api.dto.MemberResponse;
import com.grioteproject.platform.member.api.dto.ProfileUpdateRequest;
import com.grioteproject.platform.member.application.ProfileService;
import com.grioteproject.platform.shared.security.CurrentAccount;
import com.grioteproject.platform.storage.api.Uploads;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users/me")
public class ProfileController {

    private final ProfileService profiles;

    ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public MemberResponse get(Authentication authentication) {
        return MemberResponse.of(profiles.find(CurrentAccount.id(authentication)));
    }

    @PutMapping
    public MemberResponse update(@Valid @RequestBody ProfileUpdateRequest request, Authentication authentication) {
        return MemberResponse.of(profiles.update(CurrentAccount.id(authentication),
                request.firstName(), request.lastName(), request.toChanges()));
    }

    @PutMapping("/contact-preference")
    public MemberResponse allowContact(@Valid @RequestBody ContactPreferenceRequest request, Authentication authentication) {
        return MemberResponse.of(profiles.allowContact(CurrentAccount.id(authentication), request.contactable()));
    }

    @PutMapping("/email-visibility")
    public MemberResponse showEmail(@Valid @RequestBody EmailVisibilityRequest request, Authentication authentication) {
        return MemberResponse.of(profiles.showEmail(CurrentAccount.id(authentication), request.emailPublic()));
    }

    @PostMapping(value = "/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MemberPictureResponse setPicture(@RequestPart(value = "image", required = false) MultipartFile image,
                                            Authentication authentication) {
        return new MemberPictureResponse(MemberResponse.of(
                profiles.setPicture(CurrentAccount.id(authentication), Uploads.of(image))));
    }

    @DeleteMapping("/profile-picture")
    public MemberPictureResponse removePicture(Authentication authentication) {
        return new MemberPictureResponse(MemberResponse.of(profiles.removePicture(CurrentAccount.id(authentication))));
    }
}
