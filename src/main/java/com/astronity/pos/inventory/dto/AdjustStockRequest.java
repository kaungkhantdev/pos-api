package com.astronity.pos.inventory.dto;

import com.astronity.pos.inventory.enums.AdjustReason;
import com.astronity.pos.inventory.enums.StockItemKind;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** count, don't calculate: staff enter what they counted, the difference is worked out (flowchart 09) */
public record AdjustStockRequest(
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotNull(message = "Item kind is required")
        StockItemKind itemKind,

        @NotNull(message = "Item is required")
        @Min(value = 1, message = "Item id must be greater than 0")
        Long itemId,

        @NotNull(message = "Counted quantity is required")
        @DecimalMin(value = "0", message = "Counted quantity can't be negative")
        BigDecimal countedQty,

        @NotNull(message = "Reason is required")
        AdjustReason reason,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {}
