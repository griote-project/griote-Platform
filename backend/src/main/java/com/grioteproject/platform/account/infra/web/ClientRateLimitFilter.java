package com.grioteproject.platform.account.infra.web;

import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.shared.dto.ApiError;
import com.grioteproject.platform.shared.exception.ErrorCode;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;

/**
 * Limits what one network address may ask of the sign-in routes, whatever account it names: the
 * per-account limits do not see someone trying one password on many accounts, or filling mailboxes.
 */
public class ClientRateLimitFilter extends OncePerRequestFilter {

    /** {@code failuresOnly}: a campus shares one address, so right passwords must not count against it. */
    public record Limit(AttemptThrottle throttle, boolean failuresOnly) {
    }

    private final Map<String, Limit> limits;
    private final ObjectMapper json;
    private final Clock clock;

    public ClientRateLimitFilter(Map<String, Limit> limits, ObjectMapper json, Clock clock) {
        this.limits = limits;
        this.json = json;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // The servlet path is decoded and normalised: an encoded letter cannot slip past the limit.
        Limit limit = "POST".equals(request.getMethod()) ? limits.get(request.getServletPath()) : null;
        if (limit == null) {
            chain.doFilter(request, response);
            return;
        }
        String client = request.getRemoteAddr();
        if (limit.throttle().blocked(client, clock.instant())) {
            refuse(request, response);
            return;
        }
        if (!limit.failuresOnly()) limit.throttle().record(client, clock.instant());
        chain.doFilter(request, response);
        if (limit.failuresOnly() && response.getStatus() == HttpStatus.BAD_REQUEST.value()) {
            limit.throttle().record(client, clock.instant());
        }
    }

    private void refuse(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, "900");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getOutputStream(), ApiError.of(ErrorCode.TOO_MANY_REQUESTS,
                "Trop de tentatives : réessayez dans quelques minutes.", request.getRequestURI()));
    }
}
