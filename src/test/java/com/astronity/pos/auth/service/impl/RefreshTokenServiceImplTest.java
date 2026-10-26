package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.entity.RefreshToken;
import com.astronity.pos.auth.entity.User;
import com.astronity.pos.auth.exception.InvalidRefreshTokenException;
import com.astronity.pos.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RefreshTokenServiceImplTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-10-19T08:00:00Z"),
            ZoneOffset.UTC
    );
    private static final LocalDateTime NOW =
            LocalDateTime.now(CLOCK);

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenServiceImpl refreshTokenService;
    private User user;

    @BeforeEach
    public void setUp() {
        refreshTokenService = new RefreshTokenServiceImpl(refreshTokenRepository);
        user = User.builder()
                .id(1L)
                .email("test@example.com")
                .build();
    }

    @Test
    void create_savesHashNotRawToken()
    {
        String rawToken = refreshTokenService.createRefreshToken(user);
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);

        verify(refreshTokenRepository).save(captor.capture());
        assertSame(user, captor.getValue().getUser());
        assertEquals(43,  captor.getValue().getTokenHash().length());
    }

    @Test
    void consumeRefreshToken_withRevokedToken_throws()
    {
        RefreshToken token = RefreshToken.builder()
                .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .revokedAt(Instant.now())
                .build();

        when(refreshTokenRepository.findByTokenHash(any()))
                .thenReturn(Optional.of(token));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.consumeRefreshToken("raw")
        );
    }

    @Test
    void consumeRefreshToken_withExpiredToken_throws()
    {
        RefreshToken token = RefreshToken.builder()
                .expiresAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .revokedAt(Instant.now())
                .build();
        when(refreshTokenRepository.findByTokenHash(any()))
                .thenReturn(Optional.of(token));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.consumeRefreshToken("raw")
        );
    }

    @Test
    void consumeRefreshToken_withActiveToken_revokesItAndReturnsUser()
    {
        RefreshToken token = RefreshToken.builder()
                .user(user)
                .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .build();
        when(refreshTokenRepository.findByTokenHash(any()))
                .thenReturn(Optional.of(token));
        assertEquals(user, refreshTokenService.consumeRefreshToken("raw"));
        assertNotNull(token.getRevokedAt());
    }

    @Test
    void revokeRefreshToken_withValidToken_shouldRevokeToken()
    {
        String refreshToken = "my-valid-token";

        RefreshToken token = RefreshToken.builder()
                .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .revokedAt(Instant.now())
                .build();
        when(refreshTokenRepository.findByTokenHash(any()))
            .thenReturn(Optional.of(token));

        refreshTokenService.revokeRefreshToken(refreshToken);
        assertNotNull(token.getRevokedAt());
    }
}
