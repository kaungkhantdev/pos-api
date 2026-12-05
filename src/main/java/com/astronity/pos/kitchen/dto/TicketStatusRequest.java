package com.astronity.pos.kitchen.dto;

import com.astronity.pos.kitchen.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record TicketStatusRequest(
        @NotNull(message = "Status is required")
        TicketStatus status
) {}
