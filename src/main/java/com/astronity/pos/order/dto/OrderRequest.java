package com.astronity.pos.order.dto;

import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OrderRequest (
        @NotNull(message = "Store Id is required.")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotNull(message = "Order Type is required")
        OrderType orderType,

        @NotNull(message = "Order Status is required")
        OrderStatus orderStatus,

        String description,

        @NotNull(message = "Customer Id is required.")
        @Min(value = 1, message = "Customer Id must be greater than 0")
        Long customerId,

        @NotNull(message = "User Id is required.")
        @Min(value = 1, message = "User Id must be greater than 0")
        Long userId,

        Integer guests,

        @NotNull(message = "Subtotal is required.")
        BigDecimal subtotal,

        @NotNull(message = "Tax Rate is required.")
        BigDecimal taxRate,

        @NotNull(message = "Tax Amount is required.")
        BigDecimal taxAmount,

        @NotNull(message = "Total is required.")
        BigDecimal total,

        String note
) {}
