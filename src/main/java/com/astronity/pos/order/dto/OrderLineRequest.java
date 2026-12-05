package com.astronity.pos.order.dto;

import jakarta.validation.constraints.*;

import java.util.List;

/** a cart line: price, name and cost are taken from the product, never from the client */
public record OrderLineRequest(
        @NotNull(message = "Product is required")
        @Min(value = 1, message = "Product id must be greater than 0")
        Long productId,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 99, message = "Quantity must be at most 99")
        Integer qty,

        @Size(max = 255, message = "Note must be at most 255 characters")
        String note,

        List<@NotNull Long> modifierIds
) {}
