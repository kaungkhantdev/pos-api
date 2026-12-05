package com.astronity.pos.user.dto;

import com.astronity.pos.user.enums.UserStatus;

import java.time.LocalDateTime;
import java.util.List;

/** a row of the Staff screen: one person and their roles at this store */
public record StaffUserResponse(
        Long id,
        String name,
        String username,
        String email,
        List<Long> roleIds,
        UserStatus status,
        /** sign-in is blocked until then, after too many wrong passwords */
        LocalDateTime lockedUntil,
        int failedAttempts,
        LocalDateTime lastLoginAt
) {}
