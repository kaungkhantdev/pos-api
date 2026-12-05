package com.astronity.pos.order.dto;

import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.order.enums.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** an order with everything the Orders detail panel and the POS need */
public record OrderResponse(
        Long id,
        String orderNo,
        /** takeaway A-232 / delivery D-117 */
        String pickupNo,
        Long storeId,
        OrderType orderType,
        OrderStatus status,
        /** what the Orders screen shows: open, preparing, ready, served, paid, part_refunded, refunded, voided, held */
        String stage,
        List<TableRef> tables,
        Integer guests,
        CustomerRef customer,
        Delivery delivery,
        PersonRef cashier,
        String note,
        BigDecimal subtotal,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal discountAmount,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal refunded,
        BigDecimal due,
        LocalDateTime openedAt,
        LocalDateTime heldAt,
        LocalDateTime closedAt,
        List<Line> items,
        List<Ticket> tickets,
        List<PaymentLine> payments,
        ReceiptRef receipt
) {
    public record TableRef(Long id, String name) {}

    public record CustomerRef(Long id, String name, String phone) {}

    public record PersonRef(Long id, String name) {}

    public record Delivery(String recipientName, String phone, String address, String note) {}

    public record LineModifier(Long modifierId, String name, BigDecimal priceDelta) {}

    public record Line(
            Long id,
            Long productId,
            String name,
            int qty,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            String note,
            OrderItemStatus status,
            String voidReason,
            List<LineModifier> modifiers
    ) {}

    public record TicketLine(Long orderItemId, String name, int qty, String note, List<String> modifiers, boolean isVoid) {}

    public record Ticket(
            Long id,
            String ticketNo,
            Long stationId,
            String stationName,
            TicketStatus status,
            boolean isPriority,
            /** sent after the first ticket of the order: "added" items */
            boolean added,
            LocalDateTime createdAt,
            LocalDateTime startedAt,
            LocalDateTime readyAt,
            LocalDateTime servedAt,
            List<TicketLine> items
    ) {}

    public record PaymentLine(
            Long id,
            PaymentMethod method,
            /** negative = refund */
            BigDecimal amount,
            BigDecimal cashReceived,
            BigDecimal changeGiven,
            String transactionRef,
            String reason,
            String note,
            PersonRef by,
            PersonRef approvedBy,
            LocalDateTime paidAt
    ) {}

    public record ReceiptRef(String receiptNo, PersonRef issuedBy, LocalDateTime issuedAt) {}
}
