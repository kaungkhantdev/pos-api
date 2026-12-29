package com.astronity.pos.menu.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ProductInUseException extends BusinessException {
    public ProductInUseException(Long id, String usedBy) {
        super(HttpStatus.CONFLICT, "PRODUCT_IN_USE",
                "Product " + id + " cannot be deleted: " + usedBy + ". Mark it unavailable instead.");
    }
}
