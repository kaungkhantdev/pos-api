package com.astronity.pos.inventory.dto;

import java.math.BigDecimal;

public record IngredientResponse (
        Long id,
        Long storeId,
        String storeName,
        String name,
        String sku,
        String unit,
        BigDecimal reorderLevel,
        BigDecimal costPerUnit,
        int stockQty
) {}
