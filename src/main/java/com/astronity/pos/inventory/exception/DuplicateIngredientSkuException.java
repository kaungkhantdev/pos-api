package com.astronity.pos.inventory.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class DuplicateIngredientSkuException extends BusinessException {
    public DuplicateIngredientSkuException(String sku) {
        super(HttpStatus.CONFLICT, "INGREDIENT_SKU_EXISTS", "SKU " + sku + " is already used in this store");
    }
}
