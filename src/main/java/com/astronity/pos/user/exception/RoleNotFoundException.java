package com.astronity.pos.user.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class RoleNotFoundException extends NotFoundException {
    public RoleNotFoundException(Long id) {
        super("ROLE_NOT_FOUND", "Role " + id + " not found");
    }
}
