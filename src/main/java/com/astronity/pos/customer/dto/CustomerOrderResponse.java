package com.astronity.pos.customer.dto;

import com.astronity.pos.order.enums.OrderType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** one row of a customer's Purchase History */
public record CustomerOrderResponse(
        Long id,
        String orderNo,
        OrderType orderType,
        /** items on the bill, void ones left out */
        long itemCount,
        BigDecimal total,
        /** when it was paid in full */
        LocalDateTime paidAt
) {}
