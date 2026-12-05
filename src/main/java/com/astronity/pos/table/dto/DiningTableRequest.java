package com.astronity.pos.table.dto;

import com.astronity.pos.table.enums.TableSection;
import jakarta.validation.constraints.*;

/** Add / edit a table on the floor plan. Status changes through the table actions, not here. */
public record DiningTableRequest(
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotBlank(message = "Name is required")
        @Size(max = 12, message = "Name must be at most 12 characters")
        String name,

        @NotNull(message = "Section is required")
        TableSection section,

        @NotNull(message = "Seats is required")
        @Min(value = 1, message = "A table needs at least 1 seat")
        @Max(value = 30, message = "A table has at most 30 seats")
        Integer seats,

        Integer posX,
        Integer posY
) {}
