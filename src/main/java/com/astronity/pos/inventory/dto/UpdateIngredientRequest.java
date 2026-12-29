package com.astronity.pos.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Details only. The store cannot change, and stock changes go through
 * stock movements (Stock In / Adjust), never through this request.
 */
public record UpdateIngredientRequest(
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
        BigDecimal costPerUnit
) {}
