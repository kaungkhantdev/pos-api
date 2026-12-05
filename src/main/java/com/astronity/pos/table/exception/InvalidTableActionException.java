package com.astronity.pos.table.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidTableActionException extends BusinessException {
    public InvalidTableActionException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_TABLE_ACTION", message);
    }
}
