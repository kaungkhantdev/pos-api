package com.astronity.pos.kitchen.service;

import com.astronity.pos.kitchen.dto.KitchenTicketResponse;
import com.astronity.pos.kitchen.enums.TicketStatus;

import java.util.List;

public interface KitchenTicketService {
    /** stationId null = every station */
    List<KitchenTicketResponse> getBoard(Long storeId, Long stationId);
    KitchenTicketResponse moveTo(Long id, TicketStatus status);
    KitchenTicketResponse setPriority(Long id, boolean priority);
}
