package com.astronity.pos.table.dto;

import com.astronity.pos.table.enums.DiningTableStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record DiningTableRequest (
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        Long customerId,

        @NotBlank(message = "Name is required")
        @Size(min = 3, max = 100, message = "Name must be greater than 0 word")
        String name,

        @NotBlank(message = "Section is required")
        @Min(value = 1, message = "Section must be greater than 0 word")
        String section,

        DiningTableStatus status,

        String seat,

        LocalDateTime reservedFor,

        Integer posX,

        Integer psxY
) {}
