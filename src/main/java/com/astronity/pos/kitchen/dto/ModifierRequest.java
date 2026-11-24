package com.astronity.pos.kitchen.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ModifierRequest(
        // @Min, not @Size: @Size doesn't apply to numbers and fails every request with a 500
        @NotNull(message = "Store Id is required")
        @Min(value = 1, message = "Store id must be greater than 0.")
        Long storeId,

        @NotNull(message = "Ingredient Id is required")
        @Min(value = 1, message = "Ingredient id must be greater than 0.")
        Long ingredientId,

        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name,

        @NotNull(message = "Price delta is required.")
        BigDecimal priceDelta,

        @NotNull(message = "Ingredient Qty is required.")
        BigDecimal ingredientQty,

        Boolean isAvailable
) {}
