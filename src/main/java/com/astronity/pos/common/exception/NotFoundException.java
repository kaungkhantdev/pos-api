package com.astronity.pos.common.exception;

import org.springframework.http.HttpStatus;

public abstract class NotFoundException extends BusinessException {
    protected NotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }
}
