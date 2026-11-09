package com.astronity.pos.menu.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class CategoryNotFoundException extends NotFoundException {
    public CategoryNotFoundException(Long id) {
        super("CATEGORY_NOT_FOUND", "Category with id " + id + " not found");
    }
}
