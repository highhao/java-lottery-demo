package com.robinstech.application.worker.account;

import com.robinstech.application.dao.entity.GuestAccessDo;
import com.robinstech.application.dao.repository.GuestAccessRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GuestTokenWorker {
    private final GuestAccessRepository guests;
    private final SecureRandom random = new SecureRandom();

    public String create() {
        final byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        final String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        guests.save(new GuestAccessDo(hash(token), "guest:" + UUID.randomUUID(), Instant.now().plusSeconds(86400)));
        return token;
    }

    public String authenticate(final String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) return null;
        return guests.findById(hash(token)).filter(guest -> guest.getExpiresAt().isAfter(Instant.now()))
                .map(GuestAccessDo::getPrincipal).orElse(null);
    }

    private String hash(final String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
