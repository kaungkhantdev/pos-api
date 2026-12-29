package com.astronity.pos.order.service;

import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.entity.KitchenTicketItem;
import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.entity.OrderItem;
import com.astronity.pos.order.entity.OrderItemModifier;
import com.astronity.pos.order.entity.Payment;
import com.astronity.pos.order.enums.DiscountType;
import com.astronity.pos.order.enums.OrderItemStatus;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.PaymentMethod;
import com.astronity.pos.order.mapper.OrderMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OrderCalculatorTest {
    private final OrderCalculator calculator = new OrderCalculator();

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private OrderItem line(Order order, String price, String cost, int qty, String... modifierPriceAndCost) {
        OrderItem item = OrderItem.builder().order(order).productName("x").unitPrice(bd(price))
                .unitCost(cost == null ? null : bd(cost)).qty(qty).lineTotal(BigDecimal.ZERO).build();
        for (int i = 0; i < modifierPriceAndCost.length; i += 2) {
            String mCost = modifierPriceAndCost[i + 1];
            item.getModifiers().add(OrderItemModifier.builder().priceDelta(bd(modifierPriceAndCost[i]))
                    .unitCost(mCost.isEmpty() ? null : bd(mCost)).build());
        }
        calculator.priceLine(item);
        order.getItems().add(item);
        return item;
    }

    private Order order(String taxRate) {
        return Order.builder().taxRate(bd(taxRate)).status(OrderStatus.open).build();
    }

    @Test
    void line_includesModifiers_inPriceAndCost() {
        OrderItem item = line(order("7"), "120", "13.2", 2, "15", "4.5", "0", "");
        assertEquals(bd("270.00"), item.getLineTotal());
        assertEquals(bd("35.40"), item.getLineCost());
    }

    @Test
    void pricesIncludingTax_takeTheTaxOut() {
        Order o = order("7");
        line(o, "107", "50", 1);
        calculator.total(o, true);
        assertEquals(bd("107.00"), o.getTotal());
        assertEquals(bd("7.00"), o.getTaxAmount());
    }

    @Test
    void pricesWithoutTax_addIt() {
        Order o = order("7");
        line(o, "100", "50", 1);
        calculator.total(o, false);
        assertEquals(bd("7.00"), o.getTaxAmount());
        assertEquals(bd("107.00"), o.getTotal());
    }

    @Test
    void discount_percentOrAmount_cappedAtTheSubtotal() {
        Order o = order("0");
        line(o, "200", "10", 1);
        o.setDiscountType(DiscountType.percent);
        o.setDiscountValue(bd("10"));
        calculator.total(o, true);
        assertEquals(bd("20.00"), o.getDiscountAmount());
        assertEquals(bd("180.00"), o.getTotal());

        o.setDiscountType(DiscountType.amount);
        o.setDiscountValue(bd("500"));
        calculator.total(o, true);
        assertEquals(bd("200.00"), o.getDiscountAmount());
        assertEquals(bd("0.00"), o.getTotal());
    }

    @Test
    void voidItems_dontCount_andAnUnknownCostMakesTheOrderCostUnknown() {
        Order o = order("0");
        line(o, "100", "30", 1);
        OrderItem gone = line(o, "50", "10", 1);
        gone.setStatus(OrderItemStatus.void_);
        calculator.total(o, true);
        assertEquals(bd("100.00"), o.getTotal());
        assertEquals(bd("30.00"), o.getTotalCost());

        line(o, "40", null, 1);
        calculator.total(o, true);
        assertNull(o.getTotalCost());
    }

    @Test
    void stage_followsTheTicketsThenThePayments() {
        Order o = order("0");
        OrderItem item = line(o, "100", "1", 1);
        assertEquals("open", OrderMapper.stage(o));

        KitchenTicket ticket = KitchenTicket.builder().order(o).status(TicketStatus.preparing).build();
        ticket.getItems().add(KitchenTicketItem.builder().ticket(ticket).orderItem(item).qty(BigDecimal.ONE).build());
        o.getTickets().add(ticket);
        assertEquals("preparing", OrderMapper.stage(o));
        ticket.setStatus(TicketStatus.ready);
        assertEquals("ready", OrderMapper.stage(o));
        ticket.setStatus(TicketStatus.served);
        assertEquals("served", OrderMapper.stage(o));

        calculator.total(o, true);
        o.setStatus(OrderStatus.paid);
        o.getPayments().add(Payment.builder().method(PaymentMethod.cash).amount(bd("100")).build());
        assertEquals("paid", OrderMapper.stage(o));
        o.getPayments().add(Payment.builder().method(PaymentMethod.cash).amount(bd("-40")).build());
        assertEquals("part_refunded", OrderMapper.stage(o));
        o.getPayments().add(Payment.builder().method(PaymentMethod.cash).amount(bd("-60")).build());
        assertEquals("refunded", OrderMapper.stage(o));

        o.setStatus(OrderStatus.cancel);
        assertEquals("voided", OrderMapper.stage(o));
    }
}
