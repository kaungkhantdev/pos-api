package com.astronity.pos.inventory.dto;

import com.astronity.pos.inventory.enums.MovementType;
import com.astronity.pos.inventory.enums.StockItemKind;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** a row of Movement History */
public record StockMovementResponse(
        Long id,
        StockItemKind itemKind,
        Long itemId,
        String itemName,
        MovementType type,
        /** +400, -2 */
        BigDecimal change,
        /** on hand after this movement */
        BigDecimal balance,
        /** stock in: paid per unit; sale: cost per unit charged to the order */
        BigDecimal unitCost,
        /** stock_in, sale, or the adjust reason (damaged, expired, …) */
        String reason,
        String note,
        /** sales only */
        String orderNo,
        String by,
        LocalDateTime at
) {}
