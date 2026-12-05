package com.astronity.pos.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateIngredientRequest(
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name,

        @NotBlank(message = "SKU is required")
        @Size(max = 255, message = "SKU must be at most 255 characters")
        String sku,

        @NotBlank(message = "Unit is required")
        @Pattern(regexp = "g|ml|pcs", message = "Unit must be g, ml or pcs")
        String unit,

        @NotNull(message = "Reorder level is required")
        @PositiveOrZero(message = "Reorder level must be 0 or more")
        BigDecimal reorderLevel,

        @NotNull(message = "Cost per unit is required")
        @PositiveOrZero(message = "Cost per unit must be 0 or more")
        BigDecimal costPerUnit,

        /* Optional. Recorded as a stock_in movement, never written to stock_qty directly. */
        @PositiveOrZero(message = "Opening stock must be 0 or more")
        Integer openingStock
) {}
