package com.astronity.pos.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything the Reports screen shows for one period. Sales count paid orders (paid or completed) by when they
 * were paid. Profit leaves out orders without a recorded cost (sold before V13) and says how many those are.
 */
public record ReportResponse(
        ReportPeriod period,
        LocalDate from,
        LocalDate to,
        Summary summary,
        Trend dailyTrend,
        Trend monthlyTrend,
        List<ProductSales> products,
        List<StaffSales> staff,
        List<IngredientUsage> ingredientUsage,
        Profit profit,
        List<ProfitItem> profitItems,
        List<ProfitOrder> profitOrders
) {
    /** changes are % against the period before; null when there is nothing to compare with */
    public record Summary(
            BigDecimal gross,
            Double grossChange,
            Double profitChange,
            long orders,
            Double ordersChange,
            Double avgChange
    ) {}

    public record Trend(String badge, List<String> labels, List<BigDecimal> values) {}

    public record ProductSales(String name, long units, BigDecimal revenue) {}

    public record StaffSales(String name, String role, long orders, BigDecimal sales) {}

    public record IngredientUsage(String name, BigDecimal used, String unit, BigDecimal cost) {}

    /** sums over paid orders whose cost is known */
    public record Profit(
            BigDecimal grossSales,
            BigDecimal discounts,
            /** VAT inside the prices when the store's prices include tax; else 0 */
            BigDecimal taxIncluded,
            BigDecimal cost,
            long orders,
            long uncostedOrders
    ) {}

    /** per menu item: net sales exclude VAT; order discounts aren't split across items */
    public record ProfitItem(String name, long sold, BigDecimal netSales, BigDecimal cost) {}

    public record ProfitOrder(
            String orderNo,
            LocalDateTime at,
            /** Dine-in · T6, Takeaway, Delivery */
            String type,
            long items,
            /** after discounts, excluding VAT */
            BigDecimal netSales,
            BigDecimal cost,
            /** e.g. "10% off", "Comped"; null = none */
            String tag
    ) {}
}
