package com.grioteproject.platform.member.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotNull;

public record EmailVisibilityRequest(
        @JsonProperty("email_public") @NotNull(message = "Précisez si votre adresse est visible.") Boolean emailPublic) {
}
