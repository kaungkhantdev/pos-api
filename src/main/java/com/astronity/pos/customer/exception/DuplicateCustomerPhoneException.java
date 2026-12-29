package com.astronity.pos.customer.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** phone is how cashiers find a customer, so one phone belongs to one customer per store */
public class DuplicateCustomerPhoneException extends BusinessException {
    public DuplicateCustomerPhoneException(String phone) {
        super(HttpStatus.CONFLICT, "CUSTOMER_PHONE_EXISTS", "A customer with phone " + phone + " already exists");
    }
}
