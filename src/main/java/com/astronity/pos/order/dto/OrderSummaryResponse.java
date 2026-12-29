package com.astronity.pos.order.dto;

import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** a row of the Orders list */
public record OrderSummaryResponse(
        Long id,
        String orderNo,
        String pickupNo,
        OrderType orderType,
        OrderStatus status,
        String stage,
        List<String> tableNames,
        String customerName,
        String cashierName,
        long itemCount,
        BigDecimal total,
        LocalDateTime openedAt,
        LocalDateTime closedAt
) {}
