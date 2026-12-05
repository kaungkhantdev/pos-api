package com.astronity.pos.user.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class UserNotFoundException extends NotFoundException {
    public UserNotFoundException(Long id) {
        super("USER_NOT_FOUND", "User id "+ id +" not found");
    }

    public UserNotFoundException() {
        super("USER_NOT_FOUND", "User not found");
    }
}
