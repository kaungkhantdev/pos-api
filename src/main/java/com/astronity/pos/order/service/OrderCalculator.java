package com.astronity.pos.order.service;

import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.entity.OrderItem;
import com.astronity.pos.order.entity.OrderItemModifier;
import com.astronity.pos.order.enums.DiscountType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Line and order totals (flowchart 04 · Payment).
 * <p>
 * subtotal = sum of line totals; discount comes off the subtotal (capped at it);
 * tax is taken out of the price when the store's prices include tax, otherwise added.
 * The tax rate is a percentage: 7.00 = 7%.
 */
@Component
public class OrderCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** (unit price + modifiers) x qty, and the same for cost */
    public void priceLine(OrderItem item) {
        BigDecimal extra = BigDecimal.ZERO;
        BigDecimal unitCost = item.getUnitCost();
        for (OrderItemModifier m : item.getModifiers()) {
            extra = extra.add(m.getPriceDelta());
            if (unitCost != null && m.getUnitCost() != null) {
                unitCost = unitCost.add(m.getUnitCost());
            }
        }
        BigDecimal qty = BigDecimal.valueOf(item.getQty());
        item.setLineTotal(money(item.getUnitPrice().add(extra).multiply(qty)));
        item.setLineCost(unitCost == null ? null : money(unitCost.multiply(qty)));
    }

    /** subtotal, discount, tax, total and cost of the order, from its non-void items */
    public void total(Order order, boolean pricesIncludeTax) {
        List<OrderItem> items = order.activeItems();

        BigDecimal subtotal = items.stream().map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setSubtotal(money(subtotal));

        BigDecimal discount = BigDecimal.ZERO;
        if (order.getDiscountType() == DiscountType.percent) {
            discount = subtotal.multiply(order.getDiscountValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        } else if (order.getDiscountType() == DiscountType.amount) {
            discount = order.getDiscountValue();
        }
        discount = money(discount.min(subtotal).max(BigDecimal.ZERO));
        order.setDiscountAmount(discount);

        BigDecimal net = subtotal.subtract(discount);
        BigDecimal rate = order.getTaxRate();
        if (pricesIncludeTax) {
            order.setTaxAmount(net.multiply(rate).divide(HUNDRED.add(rate), 2, RoundingMode.HALF_UP));
            order.setTotal(money(net));
        } else {
            BigDecimal tax = net.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            order.setTaxAmount(tax);
            order.setTotal(money(net.add(tax)));
        }

        // an unknown cost on any line makes the order's cost unknown, so reports leave it out
        boolean costKnown = items.stream().allMatch(i -> i.getLineCost() != null);
        order.setTotalCost(costKnown
                ? money(items.stream().map(OrderItem::getLineCost).reduce(BigDecimal.ZERO, BigDecimal::add))
                : null);
    }
}
