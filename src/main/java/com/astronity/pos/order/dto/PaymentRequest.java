package com.astronity.pos.order.dto;

import com.astronity.pos.order.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** one payment; more than one makes a split payment (flowchart 04) */
public record PaymentRequest(
        @NotNull(message = "Payment method is required")
        PaymentMethod method,

        /** what this payment covers; at most what is still due */
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be more than 0")
        BigDecimal amount,

        /** cash only: what the customer handed over; the change is worked out */
        @DecimalMin(value = "0", message = "Cash received can't be negative")
        BigDecimal cashReceived,

        /** card / PromptPay reference */
        @Size(max = 255, message = "Reference must be at most 255 characters")
        String transactionRef
) {}
