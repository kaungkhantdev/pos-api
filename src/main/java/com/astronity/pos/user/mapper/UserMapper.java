package com.astronity.pos.user.mapper;

import com.astronity.pos.user.dto.UserAccountResponse;
import com.astronity.pos.user.dto.UserResponse;
import com.astronity.pos.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    public UserResponse toUserResponse(User user, Long storeId) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getUsername(),
                user.getStatus(),
                storeId
        );
    }

    public UserAccountResponse toUserAccountResponse(User user) {
        return new UserAccountResponse(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getStatus(),
                user.getFailedLoginAttempts(),
                user.getLockedUntil()
        );
    }
}
