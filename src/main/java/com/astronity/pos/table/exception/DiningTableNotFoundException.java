package com.astronity.pos.table.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class DiningTableNotFoundException extends NotFoundException {
    public DiningTableNotFoundException(Long id) {
        super("DINING_TABLE_NOT_FOUND", "Dining Table " + id + " not found");
    }
}
