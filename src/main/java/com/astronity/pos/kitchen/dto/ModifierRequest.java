package com.astronity.pos.kitchen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ModifierRequest(
        @NotNull(message = "Store Id is required")
        @Size(min = 1, message = "Store id must be greater than 0.")
        Long storeId,

        @NotNull(message = "Ingredient Id is required")
        @Size(min = 1, message = "Ingredient id must be greater than 0.")
        Long ingredientId,

        @NotBlank(message = "Name is required")
        String name,

        @NotNull(message = "Price delta is required.")
        BigDecimal priceDelta,

        @NotNull(message = "Ingredient Qty is required.")
        BigDecimal ingredientQty,

        Boolean isAvailable
) {}
