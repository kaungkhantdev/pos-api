package com.astronity.pos.order.dto;

import com.astronity.pos.order.enums.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** money given back after payment: saved as a payment with a negative amount (flowchart 11) */
public record RefundRequest(
        @NotNull(message = "Refund amount is required")
        @DecimalMin(value = "0.01", message = "Refund must be more than 0")
        BigDecimal amount,

        @NotNull(message = "Refund method is required")
        PaymentMethod method,

        @NotBlank(message = "Reason is required")
        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {}
