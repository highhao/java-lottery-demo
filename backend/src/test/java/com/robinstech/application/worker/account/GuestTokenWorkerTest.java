package com.robinstech.application.worker.account;

import com.robinstech.application.dao.entity.GuestAccessDo;
import com.robinstech.application.dao.repository.GuestAccessRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GuestTokenWorkerTest {
    private final GuestAccessRepository guests = mock(GuestAccessRepository.class);
    private final GuestTokenWorker worker = new GuestTokenWorker(guests);

    @Test
    @DisplayName("訪客憑證維持 43 字元，資料庫保存雜湊及 24 小時有效期限")
    void createdTokenPreservesFormatHashAndExpiry() {
        final Instant before = Instant.now();
        final String token = worker.create();
        final Instant after = Instant.now();
        final var saved = ArgumentCaptor.forClass(GuestAccessDo.class);
        verify(guests).save(saved.capture());
        assertTrue(token.matches("[A-Za-z0-9_-]{43}"));
        assertNotEquals(token, saved.getValue().getTokenHash());
        assertTrue(saved.getValue().getPrincipal().startsWith("guest:"));
        assertFalse(saved.getValue().getExpiresAt().isBefore(before.plusSeconds(86400)));
        assertFalse(saved.getValue().getExpiresAt().isAfter(after.plusSeconds(86400)));
    }

    @Test
    @DisplayName("有效訪客憑證可識別身分，過期憑證不可使用")
    void expiredTokenIsRejected() {
        final String token = "A".repeat(43);
        when(guests.findById(anyString())).thenReturn(
                Optional.of(new GuestAccessDo("hash", "guest:test", Instant.now().plusSeconds(60))),
                Optional.of(new GuestAccessDo("hash", "guest:test", Instant.now().minusSeconds(1))));
        assertEquals("guest:test", worker.authenticate(token));
        assertNull(worker.authenticate(token));
        assertNull(worker.authenticate("invalid"));
    }
}
