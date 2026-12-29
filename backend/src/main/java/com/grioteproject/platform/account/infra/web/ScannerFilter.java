package com.grioteproject.platform.account.infra.web;

import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.shared.dto.ApiError;
import com.grioteproject.platform.shared.exception.ErrorCode;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.regex.Pattern;

/**
 * Shuts the API for a while to an address that looks for secrets (.env, .git, config files). Only paths
 * no page of ours ever asks for count: a mobile network or a campus shares one address between many
 * members, so an expired session or a mistyped link must never shut them out.
 */
public class ScannerFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ScannerFilter.class);

    private static final Pattern PROBE = Pattern.compile(
            "/\\.(?!well-known(/|$))"
            + "|\\.(php\\d?|aspx?|jsp|cgi|sql|bak|ini|ya?ml|env)(/|$)"
            + "|/(wp-[a-z]+|phpmyadmin|phpinfo|cgi-bin|graphql|env)(/|$)"
            + "|/(appsettings|config|runtime-config|env|settings|secrets|credentials)[^/]*\\.js(on)?$",
            Pattern.CASE_INSENSITIVE);

    /** The proxy's own side of the network: blocking it would shut out everyone it speaks for. */
    private static final Pattern INTERNAL = Pattern.compile(
            "127\\..*|10\\..*|192\\.168\\..*|172\\.(1[6-9]|2\\d|3[01])\\..*|::1|0:0:0:0:0:0:0:1|f[cd].*",
            Pattern.CASE_INSENSITIVE);

    private final AttemptThrottle probes;
    private final ObjectMapper json;
    private final Clock clock;

    public ScannerFilter(AttemptThrottle probes, ObjectMapper json, Clock clock) {
        this.probes = probes;
        this.json = json;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String client = request.getRemoteAddr();
        Instant now = clock.instant();
        if (probes.blocked(client, now)) {
            refuse(request, response);
            return;
        }
        if (isProbe(request.getRequestURI()) && !INTERNAL.matcher(client).matches()) {
            probes.record(client, now);
            if (probes.blocked(client, now)) log.warn("Scanner blocked: {}", client);
        }
        chain.doFilter(request, response);
    }

    static boolean isProbe(String path) {
        return !path.startsWith("/api/files/") && PROBE.matcher(path).find();
    }

    private void refuse(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, "900");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getOutputStream(), ApiError.of(ErrorCode.TOO_MANY_REQUESTS,
                "Trop de requêtes suspectes depuis votre réseau : réessayez dans quelques minutes.",
                request.getRequestURI()));
    }
}
