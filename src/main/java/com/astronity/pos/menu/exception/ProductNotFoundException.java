package com.astronity.pos.menu.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class ProductNotFoundException extends NotFoundException {
    public ProductNotFoundException(Long id) {
        super("PRODUCT_NOT_FOUND", "Product with id " + id + " not found");
    }
}
