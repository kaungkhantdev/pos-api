package com.astronity.pos.kitchen.service.impl;

import com.astronity.pos.kitchen.dto.KitchenTicketResponse;
import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.entity.KitchenTicketItem;
import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.kitchen.exception.KitchenTicketNotFoundException;
import com.astronity.pos.kitchen.repository.KitchenTicketRepository;
import com.astronity.pos.kitchen.service.KitchenTicketService;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.entity.OrderItem;
import com.astronity.pos.order.entity.OrderItemModifier;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.table.entity.DiningTable;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

/** Kitchen / Barista Display (flowchart 03). */
@Service
@RequiredArgsConstructor
public class KitchenTicketServiceImpl implements KitchenTicketService {
    /** how long a served ticket stays in the Completed column */
    static final Duration COMPLETED_FOR = Duration.ofHours(2);

    private final KitchenTicketRepository kitchenTicketRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicketResponse> getBoard(Long storeId, Long stationId) {
        LocalDateTime since = now().minus(COMPLETED_FOR);
        return kitchenTicketRepository.findBoard(storeId, stationId, since, TicketStatus.served, OrderStatus.cancel)
                .stream()
                // nothing left to make once every item on it was voided
                .filter(t -> t.getItems().stream().anyMatch(i -> !i.getOrderItem().isVoid()))
                .map(KitchenTicketServiceImpl::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public KitchenTicketResponse moveTo(Long id, TicketStatus status) {
        KitchenTicket ticket = find(id);
        LocalDateTime now = now();
        ticket.setStatus(status);
        // each column stamps its time once; moving back clears the later ones
        switch (status) {
            case queued -> {
                ticket.setStartedAt(null);
                ticket.setReadyAt(null);
                ticket.setServedAt(null);
            }
            case preparing -> {
                if (ticket.getStartedAt() == null) ticket.setStartedAt(now);
                ticket.setReadyAt(null);
                ticket.setServedAt(null);
            }
            case ready -> {
                if (ticket.getStartedAt() == null) ticket.setStartedAt(now);
                if (ticket.getReadyAt() == null) ticket.setReadyAt(now);
                ticket.setServedAt(null);
            }
            case served -> {
                if (ticket.getStartedAt() == null) ticket.setStartedAt(now);
                if (ticket.getReadyAt() == null) ticket.setReadyAt(now);
                ticket.setServedAt(now);
            }
        }
        followTickets(ticket.getOrder());
        return toResponse(ticket);
    }

    @Override
    @Transactional
    public KitchenTicketResponse setPriority(Long id, boolean priority) {
        KitchenTicket ticket = find(id);
        ticket.setIsPriority(priority);
        return toResponse(ticket);
    }

    /**
     * Every ticket served: a dine-in order is served (flowchart 01), a paid takeaway or delivery is completed
     * (flowchart 02). A ticket moved back undoes that.
     */
    static void followTickets(Order order) {
        boolean allServed = order.getTickets().stream()
                .filter(t -> t.getItems().stream().anyMatch(i -> !i.getOrderItem().isVoid()))
                .allMatch(t -> t.getStatus() == TicketStatus.served);
        OrderStatus status = order.getStatus();
        if (order.getOrderType() == OrderType.dine_in) {
            if (allServed && status == OrderStatus.open) order.setStatus(OrderStatus.served);
            if (!allServed && status == OrderStatus.served) order.setStatus(OrderStatus.open);
        } else {
            if (allServed && status == OrderStatus.paid) order.setStatus(OrderStatus.completed);
            if (!allServed && status == OrderStatus.completed) order.setStatus(OrderStatus.paid);
        }
    }

    /** local time, like created_at (@CreationTimestamp); the Clock bean itself is UTC */
    private LocalDateTime now() {
        return LocalDateTime.now(clock.withZone(ZoneId.systemDefault()));
    }

    private KitchenTicket find(Long id) {
        return kitchenTicketRepository.findById(id).orElseThrow(() -> new KitchenTicketNotFoundException(id));
    }

    static String ref(Order order) {
        if (order.getOrderType() == OrderType.dine_in) {
            return order.getTables().stream().map(DiningTable::getName).collect(Collectors.joining(", "));
        }
        return order.getPickupNo() != null ? order.getPickupNo() : order.getOrderNo();
    }

    static KitchenTicketResponse toResponse(KitchenTicket t) {
        Order order = t.getOrder();
        return new KitchenTicketResponse(
                t.getId(),
                t.getTicketNo(),
                order.getId(),
                order.getOrderNo(),
                order.getOrderType(),
                ref(order),
                t.getStation().getId(),
                t.getStation().getName(),
                t.getStatus(),
                Boolean.TRUE.equals(t.getIsPriority()),
                t.getCreatedAt(),
                t.getStartedAt(),
                t.getReadyAt(),
                t.getServedAt(),
                t.getItems().stream().map(KitchenTicketServiceImpl::item).toList()
        );
    }

    private static KitchenTicketResponse.Item item(KitchenTicketItem i) {
        OrderItem item = i.getOrderItem();
        return new KitchenTicketResponse.Item(
                item.getId(),
                item.getProductName(),
                i.getQty().intValue(),
                item.getNote(),
                item.getModifiers().stream().map(OrderItemModifier::getName).toList(),
                item.isVoid()
        );
    }
}
