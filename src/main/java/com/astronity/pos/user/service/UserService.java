package com.astronity.pos.user.service;

import com.astronity.pos.user.dto.UserAccountResponse;
import com.astronity.pos.user.dto.UserResponse;

import java.time.LocalDateTime;
import java.util.Optional;

public interface UserService {
    UserResponse getByUsername(String username);

    Optional<UserAccountResponse> findAccount(String username);

    UserAccountResponse getAccount(Long userId);

    void recordLoginSuccess(Long userId, LocalDateTime at);

    void recordLoginFailure(Long userId, int failedAttempts, LocalDateTime lockedUntil);
}
