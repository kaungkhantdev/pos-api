package com.astronity.pos.inventory.dto;

import java.math.BigDecimal;

/** after Stock In / Adjust: the movement written and the item as it is now */
public record StockChangeResponse(
        StockMovementResponse movement,
        int stockQty,
        /** cost of one unit: ingredients.cost_per_unit or products.cost_price; null = not set */
        BigDecimal cost
) {}
