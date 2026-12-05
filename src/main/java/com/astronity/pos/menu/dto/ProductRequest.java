package com.astronity.pos.menu.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Create / edit a menu item.
 * <ul>
 *   <li>trackStock = true: a bought-in item (bottled drink, cake slice). No recipe; may have costPrice
 *       and, on create, openingStock.</li>
 *   <li>trackStock = false: made to order. Needs a recipe; its cost comes from the recipe.</li>
 * </ul>
 * Stock is never set here after create: use stock in / adjust, which write a stock_movements row.
 */
public record ProductRequest(
        @NotNull(message = "Store Id is required.")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotNull(message = "Category Id is required.")
        @Min(value = 1, message = "Category ID must be greater than 0")
        Long categoryId,

        @NotNull(message = "Station Id is required.")
        @Min(value = 1, message = "Station ID must be greater than 0")
        Long stationId,

        @Size(max = 255, message = "Item code must be at most 255 characters")
        String sku,

        @Size(max = 255, message = "Barcode must be at most 255 characters")
        String barcode,

        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
        String name,

        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Price must have up to 10 integer digits and 2 decimal places")
        BigDecimal price,

        /** bought-in items only: what one unit costs the store; ignored for made-to-order items */
        @DecimalMin(value = "0.00", message = "Cost price cannot be negative")
        @Digits(integer = 8, fraction = 4, message = "Cost price must have up to 8 integer digits and 4 decimal places")
        BigDecimal costPrice,

        /** photo URL; null = no photo */
        @Size(max = 2048, message = "Image URL is too long")
        String imageUrl,

        Boolean isAvailable,
        Boolean isFavorite,

        @NotNull(message = "Track stock is required")
        Boolean trackStock,

        /** create only, bought-in items only: stock on hand when the item is added */
        @Min(value = 0, message = "Opening stock cannot be negative")
        Integer openingStock,

        /** made-to-order items: ingredients used per item sold */
        @Valid
        List<@NotNull(message = "Recipe line is required") RecipeItemRequest> recipe,

        /** modifiers the cashier can pick for this item */
        List<@NotNull(message = "Modifier Id is required") @Min(value = 1, message = "Modifier ID must be greater than 0") Long> modifierIds
) {
    public ProductRequest {
        recipe = recipe == null ? List.of() : List.copyOf(recipe);
        modifierIds = modifierIds == null ? List.of() : List.copyOf(modifierIds);
    }
}
