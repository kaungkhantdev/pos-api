package com.astronity.pos.order.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** the request doesn't make sense for this order, e.g. a dine-in order without a table */
public class InvalidOrderException extends BusinessException {
    public InvalidOrderException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_ORDER", message);
    }
}
