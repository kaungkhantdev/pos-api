package com.astronity.pos.order.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** e.g. paying more than is due, too little cash, or refunding more than was paid */
public class PaymentException extends BusinessException {
    public PaymentException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }
}
