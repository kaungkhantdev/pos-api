package com.astronity.pos.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** where a delivery order goes; copied onto the order (order_deliveries) */
public record DeliveryRequest(
        @Size(max = 255, message = "Name must be at most 255 characters")
        String recipientName,

        @Size(max = 50, message = "Phone must be at most 50 characters")
        String phone,

        @NotBlank(message = "Delivery address is required")
        String address,

        @Size(max = 255, message = "Note must be at most 255 characters")
        String note
) {}
