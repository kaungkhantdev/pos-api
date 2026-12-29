package com.astronity.pos.table.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** One reservation per table at a time (flowchart 07). */
public record ReserveTableRequest(
        @NotNull(message = "Reservation time is required")
        @Future(message = "Reservation time must be in the future")
        LocalDateTime reservedFor,

        @NotNull(message = "Customer is required")
        @Min(value = 1, message = "Customer id must be greater than 0")
        Long customerId
) {}
