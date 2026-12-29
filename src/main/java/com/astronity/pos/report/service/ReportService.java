package com.astronity.pos.report.service;

import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.entity.OrderItem;
import com.astronity.pos.order.enums.DiscountType;
import com.astronity.pos.order.enums.OrderItemStatus;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.report.dto.DashboardResponse;
import com.astronity.pos.report.dto.DashboardResponse.*;
import com.astronity.pos.report.dto.ReportPeriod;
import com.astronity.pos.report.dto.ReportResponse;
import com.astronity.pos.report.dto.ReportResponse.*;
import com.astronity.pos.report.repository.ReportRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.entity.DiningTable;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Dashboard and Reports, from paid orders (paid or completed), by when they were paid. */
@Service
@RequiredArgsConstructor
public class ReportService {
    static final Set<OrderStatus> PAID = EnumSet.of(OrderStatus.paid, OrderStatus.completed);
    /** same as the Inventory screen: bought-in items are low at 5 pieces */
    static final int BOUGHT_IN_LOW_AT = 5;
    static final int PROFIT_ORDERS_SHOWN = 50;
    static final int TOP = 10;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ReportRepository reportRepository;
    private final StoreRepository storeRepository;
    private final Clock clock;

    /** a range [from, to) and the same range just before it */
    record Range(LocalDateTime from, LocalDateTime to, LocalDateTime prevFrom, LocalDateTime prevTo) {
        static Range days(LocalDate from, LocalDate toInclusive, LocalDate prevFrom) {
            long length = toInclusive.toEpochDay() - from.toEpochDay() + 1;
            return new Range(from.atStartOfDay(), toInclusive.plusDays(1).atStartOfDay(),
                    prevFrom.atStartOfDay(), prevFrom.plusDays(length).atStartOfDay());
        }
    }

    /** today, in the server's time zone (what @CreationTimestamp uses) */
    LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.systemDefault()));
    }

    static Range range(ReportPeriod period, LocalDate today) {
        return switch (period) {
            case today -> Range.days(today, today, today.minusDays(1));
            case week -> {
                LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                yield Range.days(monday, monday.plusDays(6), monday.minusWeeks(1));
            }
            case month -> {
                LocalDate first = today.withDayOfMonth(1);
                LocalDate prev = first.minusMonths(1);
                yield new Range(first.atStartOfDay(), first.plusMonths(1).atStartOfDay(),
                        prev.atStartOfDay(), first.atStartOfDay());
            }
            case year -> {
                LocalDate first = today.withDayOfYear(1);
                LocalDate prev = first.minusYears(1);
                yield new Range(first.atStartOfDay(), first.plusYears(1).atStartOfDay(),
                        prev.atStartOfDay(), first.atStartOfDay());
            }
        };
    }

    // =================== Reports ===================

    @Transactional(readOnly = true)
    public ReportResponse report(Long storeId, ReportPeriod period) {
        Store store = store(storeId);
        boolean pricesIncludeTax = !Boolean.FALSE.equals(store.getPricesIncludeTax());
        LocalDate today = today();
        Range r = range(period, today);

        Sales now = sales(storeId, r.from(), r.to());
        Sales before = sales(storeId, r.prevFrom(), r.prevTo());
        Profit profit = profit(storeId, r.from(), r.to(), pricesIncludeTax);
        Profit profitBefore = profit(storeId, r.prevFrom(), r.prevTo(), pricesIncludeTax);

        Summary summary = new Summary(
                now.total(),
                change(now.total(), before.total()),
                change(grossProfit(profitBefore) == null ? null : grossProfit(profit), grossProfit(profitBefore)),
                now.count(),
                change(BigDecimal.valueOf(now.count()), BigDecimal.valueOf(before.count())),
                change(now.average(), before.average()));

        // last 7 days, and every month of this year
        LocalDate weekStart = today.minusDays(6);
        Trend daily = new Trend("Daily sales · Last 7 days",
                days(weekStart, 7).stream().map(d -> d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).toList(),
                bucket(storeId, weekStart.atStartOfDay(), today.plusDays(1).atStartOfDay(), 7,
                        t -> (int) (t.toLocalDate().toEpochDay() - weekStart.toEpochDay())));
        LocalDate jan = today.withDayOfYear(1);
        Trend monthly = new Trend("Monthly sales · This year",
                Arrays.stream(Month.values()).map(m -> m.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).toList(),
                bucket(storeId, jan.atStartOfDay(), jan.plusYears(1).atStartOfDay(), 12, t -> t.getMonthValue() - 1));

        List<Object[]> items = reportRepository.productSales(storeId, PAID, r.from(), r.to(), OrderItemStatus.void_);
        List<ProductSales> products = items.stream().limit(TOP)
                .map(row -> new ProductSales((String) row[0], number(row[1]).longValue(), money(row[2])))
                .toList();
        List<ProfitItem> profitItems = items.stream()
                .filter(row -> row[3] != null)
                .map(row -> new ProfitItem((String) row[0], number(row[1]).longValue(),
                        net(money(row[2]), store.getTaxRate(), pricesIncludeTax), money(row[3])))
                .sorted(Comparator.comparing((ProfitItem p) -> p.netSales().subtract(p.cost())).reversed())
                .limit(TOP)
                .toList();

        Map<Long, String> roles = new HashMap<>();
        for (Object[] row : reportRepository.staffRoles(storeId)) {
            roles.putIfAbsent((Long) row[0], (String) row[1]);
        }
        List<StaffSales> staff = reportRepository.staffSales(storeId, PAID, r.from(), r.to()).stream()
                .map(row -> new StaffSales((String) row[1], roles.getOrDefault((Long) row[0], ""),
                        number(row[2]).longValue(), money(row[3])))
                .toList();

        List<IngredientUsage> usage = reportRepository.ingredientUsage(storeId, r.from(), r.to()).stream()
                .map(row -> new IngredientUsage((String) row[0], number(row[2]).negate(), (String) row[1],
                        money(number(row[3]).negate())))
                .toList();

        List<ProfitOrder> profitOrders = reportRepository
                .paidOrders(storeId, PAID, r.from(), r.to(), PageRequest.of(0, PROFIT_ORDERS_SHOWN)).stream()
                .filter(o -> o.getTotalCost() != null)
                .map(o -> profitOrder(o, pricesIncludeTax))
                .toList();

        return new ReportResponse(period, r.from().toLocalDate(), r.to().toLocalDate().minusDays(1),
                summary, daily, monthly, products, staff, usage, profit, profitItems, profitOrders);
    }

    // =================== Dashboard ===================

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(Long storeId) {
        store(storeId);
        LocalDate today = today();
        Range day = range(ReportPeriod.today, today);
        Range month = range(ReportPeriod.month, today);
        Sales todaySales = sales(storeId, day.from(), day.to());
        Sales yesterday = sales(storeId, day.prevFrom(), day.prevTo());
        Sales monthSales = sales(storeId, month.from(), month.to());
        Sales lastMonth = sales(storeId, month.prevFrom(), month.prevTo());

        Object[] tables = first(reportRepository.tables(storeId));

        // week: the last 7 days; month: weeks of this month (1–7, 8–14 …); year: months
        LocalDate weekStart = today.minusDays(6);
        Revenue week = revenue(storeId,
                days(weekStart, 7).stream().map(d -> d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).toList(),
                weekStart.atStartOfDay(), today.plusDays(1).atStartOfDay(),
                t -> (int) (t.toLocalDate().toEpochDay() - weekStart.toEpochDay()),
                weekStart.minusDays(7).atStartOfDay(), weekStart.atStartOfDay());
        LocalDate first = today.withDayOfMonth(1);
        int weeks = (first.lengthOfMonth() + 6) / 7;
        Revenue monthRevenue = revenue(storeId,
                java.util.stream.IntStream.rangeClosed(1, weeks).mapToObj(w -> "W" + w).toList(),
                first.atStartOfDay(), first.plusMonths(1).atStartOfDay(),
                t -> (t.getDayOfMonth() - 1) / 7,
                first.minusMonths(1).atStartOfDay(), first.atStartOfDay());
        LocalDate jan = today.withDayOfYear(1);
        Revenue year = revenue(storeId,
                Arrays.stream(Month.values()).map(m -> m.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).toList(),
                jan.atStartOfDay(), jan.plusYears(1).atStartOfDay(), t -> t.getMonthValue() - 1,
                jan.minusYears(1).atStartOfDay(), jan.atStartOfDay());

        List<CategorySale> categories = reportRepository
                .categorySales(storeId, PAID, month.from(), month.to(), OrderItemStatus.void_).stream()
                .map(row -> new CategorySale((String) row[0], number(row[1]).longValue()))
                .toList();

        List<LowStockItem> lowStock = new ArrayList<>();
        for (Object[] row : reportRepository.lowIngredients(storeId, PageRequest.of(0, 5))) {
            lowStock.add(new LowStockItem("ingredient", (String) row[0], (String) row[1], number(row[2]).intValue(), (String) row[3]));
        }
        for (Object[] row : reportRepository.lowProducts(storeId, BOUGHT_IN_LOW_AT, PageRequest.of(0, 5))) {
            lowStock.add(new LowStockItem("product", (String) row[0], (String) row[1], number(row[2]).intValue(), "pcs"));
        }
        lowStock.sort(Comparator.comparingInt(LowStockItem::left));

        List<RecentOrder> recent = reportRepository.paidOrders(storeId, PAID,
                        today.minusDays(30).atStartOfDay(), day.to(), PageRequest.of(0, 5)).stream()
                .map(o -> new RecentOrder(o.getId(), o.getOrderNo(),
                        o.getCustomer() == null ? "Walk-in" : o.getCustomer().getFullName(),
                        o.getTotal(), o.refundedAmount().signum() > 0 ? "refunded" : "paid", o.getClosedAt()))
                .toList();

        List<PopularItem> popular = reportRepository
                .productSales(storeId, PAID, day.from(), day.to(), OrderItemStatus.void_).stream()
                .limit(4)
                .map(row -> new PopularItem((String) row[0], number(row[1]).longValue(), money(row[2])))
                .toList();

        return new DashboardResponse(
                todaySales.total(), change(todaySales.total(), yesterday.total()),
                reportRepository.pendingTickets(storeId),
                monthSales.total(), change(monthSales.total(), lastMonth.total()),
                tables == null || tables[0] == null ? 0 : number(tables[0]).longValue(),
                tables == null ? 0 : number(tables[1]).longValue(),
                week, monthRevenue, year, categories, lowStock, recent, popular);
    }

    // =================== Helpers ===================

    record Sales(long count, BigDecimal total) {
        BigDecimal average() {
            return count == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        }
    }

    private Sales sales(Long storeId, LocalDateTime from, LocalDateTime to) {
        Object[] row = first(reportRepository.sales(storeId, PAID, from, to));
        return row == null ? new Sales(0, BigDecimal.ZERO) : new Sales(number(row[0]).longValue(), money(row[1]));
    }

    private Profit profit(Long storeId, LocalDateTime from, LocalDateTime to, boolean pricesIncludeTax) {
        Object[] row = first(reportRepository.costedSales(storeId, PAID, from, to));
        long uncosted = reportRepository.uncostedOrders(storeId, PAID, from, to);
        if (row == null) {
            return new Profit(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, uncosted);
        }
        return new Profit(money(row[1]), money(row[2]), pricesIncludeTax ? money(row[3]) : BigDecimal.ZERO.setScale(2),
                money(row[4]), number(row[0]).longValue(), uncosted);
    }

    /** gross sales − discounts − VAT inside the prices − cost; null when nothing was costed */
    private static BigDecimal grossProfit(Profit p) {
        if (p.orders() == 0) return null;
        return p.grossSales().subtract(p.discounts()).subtract(p.taxIncluded()).subtract(p.cost());
    }

    private ProfitOrder profitOrder(Order o, boolean pricesIncludeTax) {
        BigDecimal net = o.getSubtotal().subtract(o.getDiscountAmount())
                .subtract(pricesIncludeTax ? o.getTaxAmount() : BigDecimal.ZERO);
        String type = switch (o.getOrderType()) {
            case dine_in -> "Dine-in" + (o.getTables().isEmpty() ? ""
                    : " · " + o.getTables().stream().map(DiningTable::getName).collect(Collectors.joining(", ")));
            case takeaway -> "Takeaway";
            case delivery -> "Delivery";
        };
        String tag = null;
        if (o.getTotal().signum() == 0 && o.getSubtotal().signum() > 0) {
            tag = "Comped";
        } else if (o.getDiscountType() == DiscountType.percent && o.getDiscountValue().signum() > 0) {
            tag = o.getDiscountValue().stripTrailingZeros().toPlainString() + "% off";
        } else if (o.getDiscountAmount().signum() > 0) {
            tag = "฿" + o.getDiscountAmount().stripTrailingZeros().toPlainString() + " off";
        }
        long items = o.getItems().stream().filter(i -> !i.isVoid()).mapToLong(OrderItem::getQty).sum();
        return new ProfitOrder(o.getOrderNo(), o.getClosedAt(), type, items, money(net), o.getTotalCost(), tag);
    }

    /** sums of paid order totals into {@code size} slots */
    private List<BigDecimal> bucket(Long storeId, LocalDateTime from, LocalDateTime to, int size,
                                    Function<LocalDateTime, Integer> slot) {
        BigDecimal[] values = new BigDecimal[size];
        Arrays.fill(values, BigDecimal.ZERO.setScale(2));
        for (Object[] row : reportRepository.salesTimes(storeId, PAID, from, to)) {
            int i = slot.apply((LocalDateTime) row[0]);
            if (i >= 0 && i < size) values[i] = values[i].add(money(row[1]));
        }
        return List.of(values);
    }

    private Revenue revenue(Long storeId, List<String> labels, LocalDateTime from, LocalDateTime to,
                            Function<LocalDateTime, Integer> slot, LocalDateTime prevFrom, LocalDateTime prevTo) {
        List<BigDecimal> values = bucket(storeId, from, to, labels.size(), slot);
        BigDecimal total = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Revenue(labels, values, total, change(total, sales(storeId, prevFrom, prevTo).total()));
    }

    private static List<LocalDate> days(LocalDate from, int count) {
        return java.util.stream.IntStream.range(0, count).mapToObj(from::plusDays).toList();
    }

    /** % change, 1 decimal; null when there is nothing to compare with */
    public static Double change(BigDecimal now, BigDecimal before) {
        if (now == null || before == null || before.signum() == 0) return null;
        return now.subtract(before).multiply(HUNDRED).divide(before.abs(), 1, RoundingMode.HALF_UP).doubleValue();
    }

    /** a line total without the VAT inside it */
    private static BigDecimal net(BigDecimal amount, BigDecimal rate, boolean pricesIncludeTax) {
        if (!pricesIncludeTax || rate == null || rate.signum() == 0) return amount;
        return amount.multiply(HUNDRED).divide(HUNDRED.add(rate), 2, RoundingMode.HALF_UP);
    }

    private static Object[] first(List<Object[]> rows) {
        return rows.isEmpty() ? null : rows.getFirst();
    }

    private static BigDecimal number(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal b) return b;
        if (value instanceof Number n) return new BigDecimal(n.toString());
        return new BigDecimal(value.toString());
    }

    private static BigDecimal money(Object value) {
        return number(value).setScale(2, RoundingMode.HALF_UP);
    }

    private Store store(Long storeId) {
        return storeRepository.findById(storeId).orElseThrow(() -> new StoreNotFoundException(storeId));
    }
}
