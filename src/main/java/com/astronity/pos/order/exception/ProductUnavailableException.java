package com.astronity.pos.order.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** sold out (86'd) or switched off, or a modifier the product doesn't offer */
public class ProductUnavailableException extends BusinessException {
    public ProductUnavailableException(String message) {
        super(HttpStatus.CONFLICT, "PRODUCT_UNAVAILABLE", message);
    }
}
