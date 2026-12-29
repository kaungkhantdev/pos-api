package com.astronity.pos.menu.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductResponse(
        Long id,
        Long storeId,
        String storeName,
        Long categoryId,
        String categoryName,
        Long stationId,
        String stationName,
        String sku,
        String barcode,
        String name,
        String description,
        BigDecimal price,
        /** bought-in items: what the store pays per unit; null for made-to-order items */
        BigDecimal costPrice,
        /** cost of one item: costPrice, or the recipe total; null = unknown */
        BigDecimal unitCost,
        String imageUrl,
        Boolean isAvailable,
        Boolean isFavorite,
        Boolean trackStock,
        Integer stockQty,
        List<RecipeItemResponse> recipe,
        List<ProductModifierResponse> modifiers
) {
    public record RecipeItemResponse(
            Long ingredientId,
            String ingredientName,
            String unit,
            BigDecimal qty,
            BigDecimal costPerUnit,
            /** qty x costPerUnit */
            BigDecimal lineCost
    ) {}

    public record ProductModifierResponse(
            Long id,
            String name,
            BigDecimal priceDelta,
            Boolean isAvailable
    ) {}
}
