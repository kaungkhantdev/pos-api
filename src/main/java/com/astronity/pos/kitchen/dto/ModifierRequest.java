package com.astronity.pos.kitchen.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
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

        // optional: null = no stock is deducted when the modifier is chosen (e.g. "Extra spicy")
        @Min(value = 1, message = "Ingredient id must be greater than 0.")
        Long ingredientId,

        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name,

        @NotNull(message = "Price delta is required.")
        @DecimalMin(value = "0", message = "Price delta can't be negative.")
        BigDecimal priceDelta,

        // required only with an ingredient, see isIngredientQty()
        BigDecimal ingredientQty,

        Boolean isAvailable
) {
    /** named for the ingredientQty property, so a failure is reported on that field */
    @AssertTrue(message = "Ingredient Qty is required when an ingredient is chosen.")
    public boolean isIngredientQty() {
        return ingredientId == null || (ingredientQty != null && ingredientQty.signum() > 0);
    }
}
