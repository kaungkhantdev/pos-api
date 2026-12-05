package com.astronity.pos.kitchen.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StationRequest(
        @NotNull(message = "Store Id is required.")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotBlank(message = "Name is required")
        @Size(min = 3, max = 255, message = "Name must be between min 3 and max 255.")
        String name,

        @NotBlank(message = "Type is required")
        @Size(min = 3, max = 50, message = "Type must be between min 3 and max 50")
        String type,

        @NotNull(message = "Printer Id is required.")
        @Min(value = 1, message = "Printer ID must be greater than 0")
        Long printerId
) {}
