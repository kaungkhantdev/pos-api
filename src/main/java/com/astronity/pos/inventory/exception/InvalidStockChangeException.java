package com.astronity.pos.inventory.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidStockChangeException extends BusinessException {
    public InvalidStockChangeException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_STOCK_CHANGE", message);
    }
}
