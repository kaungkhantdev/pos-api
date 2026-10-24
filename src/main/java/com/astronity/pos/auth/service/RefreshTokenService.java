package com.astronity.pos.auth.service;

import com.astronity.pos.auth.entity.User;

public interface RefreshTokenService {
    String create(User user);
    User useAndRevoke(String rawToken);
    void revoke(String rawToken);
}
