package com.grioteproject.platform.account.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * The refresh token's cookie: HttpOnly so a script cannot read it, SameSite=Strict so another site
 * cannot trigger a refresh, and scoped to {@code /api/auth} so no other request carries it.
 */
@Component
class RefreshCookie {
    static final String NAME = "rt";
    private static final String PATH = "/api/auth";

    private final boolean secure;
    private final Duration maxAge;

    RefreshCookie(@Value("${app.cookie.secure:false}") boolean secure,
                  @Value("${app.jwt.refresh-ttl:P30D}") Duration maxAge) {
        this.secure = secure;
        this.maxAge = maxAge;
    }

    String set(String token) {
        return build(token, maxAge).toString();
    }

    String clear() {
        return build("", Duration.ZERO).toString();
    }

    private ResponseCookie build(String value, Duration age) {
        return ResponseCookie.from(NAME, value).httpOnly(true).secure(secure).sameSite("Strict")
                .path(PATH).maxAge(age).build();
    }
}
