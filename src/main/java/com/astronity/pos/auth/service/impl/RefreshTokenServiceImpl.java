package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.entity.RefreshToken;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.auth.exception.InvalidRefreshTokenException;
import com.astronity.pos.auth.repository.RefreshTokenRepository;
import com.astronity.pos.auth.service.RefreshTokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;


@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Value("${jwt.refresh-expiration-days}")
    private long expirationDays;

    @Override
    public String createRefreshToken(Long userId)
    {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
        // System.out.println("rawToken: " + rawToken);

        RefreshToken refreshToken = RefreshToken.builder()
                .userId(userId)
                .tokenHash(hash(rawToken))
                .expiresAt(Instant.now().plus(expirationDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    // @Transactional ensures JPA dirty checking persists the revokedAt change
    // automatically without calling repository.save().
    @Override
    @Transactional
    public Long consumeRefreshToken(String rawToken)
    {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .filter(RefreshToken::isActive)
                .orElseThrow(InvalidRefreshTokenException::new);

        refreshToken.setRevokedAt(Instant.now());
        return refreshToken.getUserId();
    }

    // @Transactional ensures JPA dirty checking persists the revokedAt change
    // automatically without calling repository.save().
    @Override
    @Transactional
    public void revokeRefreshToken(String rawToken)
    {
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(refreshToken -> refreshToken.setRevokedAt(Instant.now()));
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
