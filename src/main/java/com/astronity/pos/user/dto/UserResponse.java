package com.astronity.pos.user.dto;

import com.astronity.pos.user.enums.UserStatus;

public record UserResponse (
        Long id,
        String email,
        String name,
        String username,
        UserStatus status,
        Long storeId
) {}
