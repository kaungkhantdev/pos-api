package com.astronity.pos.menu.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class DuplicateProductSkuException extends BusinessException {
    public DuplicateProductSkuException(String sku) {
        super(HttpStatus.CONFLICT, "PRODUCT_SKU_EXISTS", "Item code " + sku + " is already used in this store");
    }
}
