package com.astronity.pos.kitchen.dto;
import java.math.BigDecimal;

public record ModifierResponse (
        Long id,

        Long storeId,
        String storeName,

        Long ingredientId,
        String ingredientName,

        String name,

        BigDecimal priceDelta,

        BigDecimal ingredientQty,

        boolean isAvailable
) {}
