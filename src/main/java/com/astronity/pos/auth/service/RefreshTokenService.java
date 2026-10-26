package com.astronity.pos.auth.service;

import com.astronity.pos.auth.entity.User;

public interface RefreshTokenService {
    String createRefreshToken(User user);
    User consumeRefreshToken(String rawToken);
    void revokeRefreshToken(String rawToken);
}
