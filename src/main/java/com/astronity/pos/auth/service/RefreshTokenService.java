package com.astronity.pos.auth.service;

import com.astronity.pos.user.entity.User;

public interface RefreshTokenService {
    String createRefreshToken(Long userId);
    Long consumeRefreshToken(String rawToken);
    void revokeRefreshToken(String rawToken);
}
