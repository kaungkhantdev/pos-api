package com.astronity.pos.user.dto;

import com.astronity.pos.user.enums.UserStatus;

import java.time.LocalDateTime;

public record UserAccountResponse(
        Long id,
        String username,
        String passwordHash,
        UserStatus status,
        int failedLoginAttempts,
        LocalDateTime lockedUntil
) {
    public boolean isDisabled() { return status == UserStatus.disabled; }
    public boolean isLockedAt(LocalDateTime now) { return lockedUntil != null && now.isBefore(lockedUntil); }
}