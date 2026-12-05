package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.entity.RefreshToken;
import com.astronity.pos.auth.exception.InvalidRefreshTokenException;
import com.astronity.pos.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {
    @Mock RefreshTokenRepository refreshTokenRepository;

    RefreshTokenServiceImpl refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenServiceImpl(refreshTokenRepository);
        ReflectionTestUtils.setField(refreshTokenService, "expirationDays", 7L);  // @Value isn't injected in unit tests
    }

    @Test
    void create_savesHashOfRawToken_notRawToken() {
        String rawToken = refreshTokenService.createRefreshToken(1L);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();

        assertEquals(1L, saved.getUserId());
        assertNotEquals(rawToken, saved.getTokenHash());
        assertEquals(sha256(rawToken), saved.getTokenHash());   // the check that would have caught the old bug
        assertTrue(saved.getExpiresAt().isAfter(Instant.now().plus(6, ChronoUnit.DAYS)));
    }

    @Test
    void consume_looksUpByHash_revokesAndReturnsUserId() {
        RefreshToken token = activeToken();
        when(refreshTokenRepository.findByTokenHash(sha256("raw"))).thenReturn(Optional.of(token));

        assertEquals(1L, refreshTokenService.consumeRefreshToken("raw"));
        assertNotNull(token.getRevokedAt());
    }

    @Test
    void consume_withRevokedToken_throws() {
        RefreshToken token = activeToken();
        token.setRevokedAt(Instant.now());
        when(refreshTokenRepository.findByTokenHash(sha256("raw"))).thenReturn(Optional.of(token));

        assertThrows(InvalidRefreshTokenException.class, () -> refreshTokenService.consumeRefreshToken("raw"));
    }

    @Test
    void consume_withExpiredToken_throws() {
        RefreshToken token = RefreshToken.builder()
                .userId(1L)
                .expiresAt(Instant.now().minus(1, ChronoUnit.DAYS))   // expired, not revoked
                .build();
        when(refreshTokenRepository.findByTokenHash(sha256("raw"))).thenReturn(Optional.of(token));

        assertThrows(InvalidRefreshTokenException.class, () -> refreshTokenService.consumeRefreshToken("raw"));
        assertNull(token.getRevokedAt());
    }

    @Test
    void consume_withUnknownToken_throws() {
        when(refreshTokenRepository.findByTokenHash(sha256("raw"))).thenReturn(Optional.empty());

        assertThrows(InvalidRefreshTokenException.class, () -> refreshTokenService.consumeRefreshToken("raw"));
    }

    @Test
    void revoke_setsRevokedAt() {
        RefreshToken token = activeToken();                     // revokedAt starts null
        when(refreshTokenRepository.findByTokenHash(sha256("my-token"))).thenReturn(Optional.of(token));

        refreshTokenService.revokeRefreshToken("my-token");

        assertNotNull(token.getRevokedAt());
    }

    @Test
    void revoke_withUnknownToken_doesNothing() {
        when(refreshTokenRepository.findByTokenHash(sha256("nope"))).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> refreshTokenService.revokeRefreshToken("nope"));
    }

    private RefreshToken activeToken() {
        return RefreshToken.builder()
                .userId(1L)
                .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .build();
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
