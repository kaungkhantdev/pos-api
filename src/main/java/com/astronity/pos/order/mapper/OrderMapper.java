package com.astronity.pos.order.mapper;

import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.entity.KitchenTicketItem;
import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.order.dto.OrderResponse;
import com.astronity.pos.order.dto.OrderResponse.*;
import com.astronity.pos.order.dto.OrderSummaryResponse;
import com.astronity.pos.order.entity.*;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    /**
     * What the Orders screen shows. Kitchen progress comes from the tickets, refunds from the payments;
     * the stored status only says open / held / served / paid / completed / cancel.
     */
    public static String stage(Order order) {
        OrderStatus status = order.getStatus();
        if (status == OrderStatus.cancel) return "voided";
        if (status == OrderStatus.held) return "held";
        if (status == OrderStatus.paid || status == OrderStatus.completed) {
            var refunded = order.refundedAmount();
            if (refunded.signum() > 0) {
                return refunded.compareTo(order.paidAmount()) >= 0 ? "refunded" : "part_refunded";
            }
            return "paid";
        }
        List<KitchenTicket> tickets = order.getTickets().stream()
                .filter(t -> t.getItems().stream().anyMatch(i -> !i.getOrderItem().isVoid()))
                .toList();
        if (tickets.isEmpty()) return status == OrderStatus.served ? "served" : "open";
        if (tickets.stream().allMatch(t -> t.getStatus() == TicketStatus.served)) return "served";
        if (tickets.stream().anyMatch(t -> t.getStatus() == TicketStatus.preparing)) return "preparing";
        if (tickets.stream().allMatch(t -> t.getStatus() == TicketStatus.ready || t.getStatus() == TicketStatus.served)) return "ready";
        return "open";
    }

    public OrderResponse toResponse(Order order, OrderDelivery delivery, Receipt receipt) {
        var customer = order.getCustomer();
        return new OrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getPickupNo(),
                order.getStore().getId(),
                order.getOrderType(),
                order.getStatus(),
                stage(order),
                order.getTables().stream().map(t -> new TableRef(t.getId(), t.getName())).toList(),
                order.getGuests(),
                customer == null ? null : new CustomerRef(customer.getId(), customer.getFullName(), customer.getPhone()),
                delivery == null ? null : new Delivery(delivery.getRecipientName(), delivery.getPhone(),
                        delivery.getAddress(), delivery.getNote()),
                person(order.getUser()),
                order.getNote(),
                order.getSubtotal(),
                order.getDiscountType(),
                order.getDiscountValue(),
                order.getDiscountAmount(),
                order.getTaxRate(),
                order.getTaxAmount(),
                order.getTotal(),
                order.paidAmount(),
                order.refundedAmount(),
                order.dueAmount(),
                order.getOpenedAt(),
                order.getHeldAt(),
                order.getClosedAt(),
                order.getItems().stream().map(this::line).toList(),
                order.getTickets().stream().map(this::ticket).toList(),
                order.getPayments().stream().map(this::payment).toList(),
                receipt == null ? null : new ReceiptRef(receipt.getReceiptNo(), person(receipt.getIssuedBy()), receipt.getIssuedAt())
        );
    }

    public OrderSummaryResponse toSummary(Order order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderNo(),
                order.getPickupNo(),
                order.getOrderType(),
                order.getStatus(),
                stage(order),
                order.getTables().stream().map(DiningTable::getName).toList(),
                order.getCustomer() == null ? null : order.getCustomer().getFullName(),
                order.getUser() == null ? null : order.getUser().getName(),
                order.activeItems().stream().mapToLong(OrderItem::getQty).sum(),
                order.getTotal(),
                order.getOpenedAt(),
                order.getClosedAt()
        );
    }

    private Line line(OrderItem item) {
        return new Line(
                item.getId(),
                item.getProduct().getId(),
                item.getProductName(),
                item.getQty(),
                item.getUnitPrice(),
                item.getLineTotal(),
                item.getNote(),
                item.getStatus(),
                item.getVoidReason(),
                item.getModifiers().stream()
                        .map(m -> new LineModifier(m.getModifier().getId(), m.getName(), m.getPriceDelta()))
                        .toList()
        );
    }

    private Ticket ticket(KitchenTicket t) {
        return new Ticket(
                t.getId(),
                t.getTicketNo(),
                t.getStation().getId(),
                t.getStation().getName(),
                t.getStatus(),
                Boolean.TRUE.equals(t.getIsPriority()),
                hasEarlierSend(t),
                t.getCreatedAt(),
                t.getStartedAt(),
                t.getReadyAt(),
                t.getServedAt(),
                t.getItems().stream().map(this::ticketLine).toList()
        );
    }

    /** "added": a later send than the order's first one (tickets of one send share a created time) */
    private static boolean hasEarlierSend(KitchenTicket t) {
        if (t.getCreatedAt() == null) return false;
        return t.getOrder().getTickets().stream()
                .anyMatch(o -> o.getCreatedAt() != null && o.getCreatedAt().isBefore(t.getCreatedAt().minusSeconds(5)));
    }

    private TicketLine ticketLine(KitchenTicketItem i) {
        OrderItem item = i.getOrderItem();
        return new TicketLine(
                item.getId(),
                item.getProductName(),
                i.getQty().intValue(),
                item.getNote(),
                item.getModifiers().stream().map(OrderItemModifier::getName).toList(),
                item.isVoid()
        );
    }

    private PaymentLine payment(Payment p) {
        return new PaymentLine(
                p.getId(),
                p.getMethod(),
                p.getAmount(),
                p.getCashReceived(),
                p.getChangeGiven(),
                p.getTransactionRef(),
                p.getReason(),
                p.getNote(),
                person(p.getUser()),
                person(p.getApprovedBy()),
                p.getPaidAt()
        );
    }

    private static PersonRef person(User user) {
        return user == null ? null : new PersonRef(user.getId(), user.getName());
    }
}
