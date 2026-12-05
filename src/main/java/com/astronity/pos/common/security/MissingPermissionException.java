package com.astronity.pos.common.security;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** the signed-in user's roles at this store don't allow it; a manager can do it instead (flowchart 12 · Override) */
public class MissingPermissionException extends BusinessException {
    public MissingPermissionException(String permission) {
        super(HttpStatus.FORBIDDEN, "MISSING_PERMISSION",
                "You need the \"" + permission + "\" permission. Ask a manager to do this.");
    }
}
