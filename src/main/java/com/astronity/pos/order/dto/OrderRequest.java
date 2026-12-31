package com.astronity.pos.order.dto;

import com.astronity.pos.order.enums.DiscountType;
import com.astronity.pos.order.enums.OrderType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Creates an order from the POS cart, or (PUT) updates an open order.
 * {@code items} are the lines not sent to the kitchen yet: on update they replace the order's pending lines.
 * Lines already sent can only be voided.
 */
public record OrderRequest(
        @NotNull(message = "Store Id is required.")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotNull(message = "Order type is required")
        OrderType orderType,

        /** dine-in: the tables the party sits at */
        List<@NotNull Long> tableIds,

        @Min(value = 1, message = "Guests must be at least 1")
        @Max(value = 99, message = "Guests must be at most 99")
        Integer guests,

        /** null = walk-in */
        Long customerId,

        /** delivery orders only */
        @Valid
        DeliveryRequest delivery,

        @NotNull(message = "Items are required")
        List<@Valid @NotNull OrderLineRequest> items,

        /** null = no discount */
        DiscountType discountType,

        @DecimalMin(value = "0", message = "Discount can't be negative")
        BigDecimal discountValue,

        @Size(max = 255, message = "Note must be at most 255 characters")
        String note
) {
    /** the discount as it is saved: 0 without a type or a value */
    public BigDecimal discountOrZero() {
        return discountType == null || discountValue == null
                ? BigDecimal.ZERO : discountValue.setScale(2, RoundingMode.HALF_UP);
    }
}
