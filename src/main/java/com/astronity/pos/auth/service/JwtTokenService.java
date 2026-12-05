package com.astronity.pos.auth.service;

import com.astronity.pos.user.dto.UserAccountResponse;
import com.astronity.pos.user.entity.User;

public interface JwtTokenService {
    String generateToken(UserAccountResponse account);
}
