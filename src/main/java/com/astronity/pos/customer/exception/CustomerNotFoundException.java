package com.astronity.pos.customer.exception;

import com.astronity.pos.common.exception.NotFoundException;
import org.springframework.http.HttpStatus;

public class CustomerNotFoundException extends NotFoundException {
    public CustomerNotFoundException(Long id) {
        super("CUSTOMER_NOT_FOUND", "Customer " + id + " not found");
    }
}
