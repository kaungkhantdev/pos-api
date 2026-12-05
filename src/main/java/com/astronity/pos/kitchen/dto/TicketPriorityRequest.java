package com.astronity.pos.kitchen.dto;

import jakarta.validation.constraints.NotNull;

public record TicketPriorityRequest(
        @NotNull(message = "Priority is required")
        Boolean isPriority
) {}
