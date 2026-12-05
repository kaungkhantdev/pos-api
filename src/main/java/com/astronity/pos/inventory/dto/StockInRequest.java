package com.astronity.pos.inventory.dto;

import com.astronity.pos.inventory.enums.StockItemKind;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** a delivery arrived (flowchart 08 · refill) */
public record StockInRequest(
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotNull(message = "Item kind is required")
        StockItemKind itemKind,

        @NotNull(message = "Item is required")
        @Min(value = 1, message = "Item id must be greater than 0")
        Long itemId,

        /** in the item's unit: g, ml or pcs */
        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "1", message = "Quantity must be at least 1")
        BigDecimal quantity,

        /** optional: the bill total for this delivery; sets the unit cost and the new average cost */
        @DecimalMin(value = "0", message = "The amount paid can't be negative")
        BigDecimal paid,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {}
