package com.astronity.pos.store.exception;

import com.astronity.pos.common.exception.NotFoundException;
import org.springframework.http.HttpStatus;

public class StoreNotFoundException extends NotFoundException {
    public StoreNotFoundException(Long id) {
        super("STORE_NOT_FOUND", "Store " + id + " not found");
    }
}
