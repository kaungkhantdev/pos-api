package com.astronity.pos.order.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** the order is paid or cancelled, so it can't be changed that way */
public class OrderClosedException extends BusinessException {
    public OrderClosedException(String orderNo, String what) {
        super(HttpStatus.CONFLICT, "ORDER_CLOSED", "Order " + orderNo + " is closed: " + what);
    }
}
