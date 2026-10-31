package com.astronity.pos.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record IngredientRequest(
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotBlank(message = "Name is required")
        @Size(min = 3, max = 100, message = "Name must be greater than 0 word")
        String name,

        @NotBlank(message = "Sku is required")
        String sku,

        @NotBlank(message = "Unit is required")
        String unit,

        @NotNull(message = "Reorder level is required")
        BigDecimal reorderLevel,

        @NotNull(message = "Cost Per Unit is required")
        BigDecimal costPerUnit,

        @NotNull(message = "Stock Qty is required")
        int stockQty
) {}
