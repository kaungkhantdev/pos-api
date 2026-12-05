package com.astronity.pos.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** voiding a sent item, or a whole unpaid order */
public record VoidRequest(
        @NotBlank(message = "Reason is required")
        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason
) {}
