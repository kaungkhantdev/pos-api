package com.astronity.pos.kitchen.dto;

import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.order.enums.OrderType;

import java.time.LocalDateTime;
import java.util.List;

/** a ticket card on the Kitchen / Barista Display */
public record KitchenTicketResponse(
        Long id,
        String ticketNo,
        Long orderId,
        String orderNo,
        OrderType orderType,
        /** where it goes: the table(s) for dine-in, the pickup / delivery number otherwise */
        String ref,
        Long stationId,
        String stationName,
        TicketStatus status,
        boolean isPriority,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime readyAt,
        LocalDateTime servedAt,
        List<Item> items
) {
    /** voided items stay on the ticket, crossed out (flowchart 11) */
    public record Item(Long orderItemId, String name, int qty, String note, List<String> modifiers, boolean isVoid) {}
}
