package com.grioteproject.platform.depot.infra.ticket;

import com.grioteproject.platform.depot.domain.model.DownloadTicket;
import com.grioteproject.platform.depot.domain.port.DownloadTickets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Signs tickets with a key of their own, derived from the secret of the access tokens: neither can pass for the other. */
@Component
class HmacDownloadTickets implements DownloadTickets {

    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] key;

    HmacDownloadTickets(@Value("${app.jwt.secret}") String secret) {
        this.key = sign(secret.getBytes(StandardCharsets.UTF_8), "document-download-ticket");
    }

    @Override
    public String write(DownloadTicket ticket) {
        String body = ticket.accountId() + "." + (ticket.admin() ? 1 : 0) + "." + ticket.depotId() + "."
                + ticket.documentId() + "." + ticket.expiresAt().getEpochSecond();
        return body + "." + signature(body);
    }

    @Override
    public Optional<DownloadTicket> read(String written) {
        int end = written == null ? -1 : written.lastIndexOf('.');
        if (end < 0) return Optional.empty();
        String body = written.substring(0, end);
        boolean ours = MessageDigest.isEqual(signature(body).getBytes(StandardCharsets.UTF_8),
                written.substring(end + 1).getBytes(StandardCharsets.UTF_8));
        if (!ours) return Optional.empty();
        String[] parts = body.split("\\.");
        return Optional.of(new DownloadTicket(Long.valueOf(parts[0]), "1".equals(parts[1]), Long.valueOf(parts[2]),
                Long.valueOf(parts[3]), Instant.ofEpochSecond(Long.parseLong(parts[4]))));
    }

    private String signature(String body) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(sign(key, body));
    }

    private static byte[] sign(byte[] key, String text) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
