package com.astronity.pos.inventory.dto;

import java.math.BigDecimal;

/** a product sold as is, counted in pieces (products.track_stock = true) */
public record BoughtInItemResponse(
        Long id,
        String name,
        String sku,
        String category,
        int stockQty,
        /** low at or below this; products have no own reorder level yet */
        int reorderLevel,
        BigDecimal costPrice
) {}
