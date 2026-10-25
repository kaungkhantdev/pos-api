package com.astronity.pos.auth.service;

import com.astronity.pos.auth.entity.User;

public interface JwtTokenService {
    String generateToken(User user);
}
