package com.astronity.pos.table.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TransferTableRequest(
        @NotNull(message = "Target table is required")
        @Min(value = 1, message = "Target table id must be greater than 0")
        Long toTableId
) {}
