package com.astronity.pos.report.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** the Dashboard: today at a glance */
public record DashboardResponse(
        BigDecimal todaySales,
        /** % against yesterday; null when yesterday had no sales */
        Double todayChange,
        /** kitchen tickets queued or being made */
        long pendingKitchen,
        BigDecimal monthRevenue,
        Double monthChange,
        long tablesOccupied,
        long tablesTotal,
        Revenue week,
        Revenue month,
        Revenue year,
        List<CategorySale> categorySales,
        List<LowStockItem> lowStock,
        List<RecentOrder> recentOrders,
        List<PopularItem> popular
) {
    /** a revenue chart: one value per label, in baht */
    public record Revenue(List<String> labels, List<BigDecimal> values, BigDecimal total, Double change) {}

    public record CategorySale(String name, long orders) {}

    /** kind: ingredient or product */
    public record LowStockItem(String kind, String name, String sku, int left, String unit) {}

    /** status: paid, or refunded when money was given back */
    public record RecentOrder(Long id, String orderNo, String customer, BigDecimal amount, String status, LocalDateTime at) {}

    public record PopularItem(String name, long sold, BigDecimal revenue) {}
}
