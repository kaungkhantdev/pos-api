package com.astronity.pos.order.dto;

import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse (
        Long id,
        String orderNo,
        Long storeId,
        String storeName,
        OrderType orderType,
        OrderStatus status,
        String description,
        Long customerId,
        String customerName,
        Long userId,
        String userName,
        Integer guests,
        BigDecimal subtotal,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal total,
        String note,
        LocalDateTime openedAt,
        LocalDateTime closedAt
) {}
