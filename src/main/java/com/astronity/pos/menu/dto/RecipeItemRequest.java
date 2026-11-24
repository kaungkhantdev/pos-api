package com.astronity.pos.menu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** One recipe line: how much of an ingredient one item uses, in the ingredient's unit. */
public record RecipeItemRequest(
        @NotNull(message = "Ingredient Id is required")
        @Min(value = 1, message = "Ingredient ID must be greater than 0")
        Long ingredientId,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.001", message = "Amount must be greater than 0")
        @Digits(integer = 9, fraction = 3, message = "Amount must have up to 9 integer digits and 3 decimal places")
        BigDecimal qty
) {}
