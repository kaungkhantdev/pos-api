package com.astronity.pos.user.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/**
 * A staff or role change that isn't allowed, e.g. USERNAME_TAKEN, LAST_ADMIN, ROLE_IN_USE, SYSTEM_ROLE.
 */
public class StaffException extends BusinessException {
    public StaffException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }

    public static StaffException conflict(String code, String message) {
        return new StaffException(HttpStatus.CONFLICT, code, message);
    }

    public static StaffException badRequest(String code, String message) {
        return new StaffException(HttpStatus.BAD_REQUEST, code, message);
    }
}
