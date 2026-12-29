package com.astronity.pos.report;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.order.dto.OrderLineRequest;
import com.astronity.pos.order.dto.OrderRequest;
import com.astronity.pos.order.dto.PaymentRequest;
import com.astronity.pos.order.enums.DiscountType;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.order.enums.PaymentMethod;
import com.astronity.pos.order.service.OrderService;
import com.astronity.pos.report.dto.DashboardResponse;
import com.astronity.pos.report.dto.ReportPeriod;
import com.astronity.pos.report.dto.ReportResponse;
import com.astronity.pos.report.service.ReportService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dashboard and Reports against the real database; rolled back. The database may hold other orders,
 * so each test compares the figures before and after paying its own order.
 */
@SpringBootTest
@Transactional
class ReportIntegrationTest {
    @Autowired ReportService reportService;
    @Autowired OrderService orderService;
    @Autowired StoreRepository storeRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired StationRepository stationRepository;
    @Autowired ProductRepository productRepository;
    @Autowired IngredientRepository ingredientRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager em;

    Store store;
    Product padThai;  // ฿120, recipe 100 g at ฿0.05 = ฿5 cost
    String name;

    @BeforeEach
    void setUp() {
        var admin = userRepository.findByUsername("admin").orElseThrow();
        var jwt = Jwt.withTokenValue("t").header("alg", "none").subject("admin").claim("userId", admin.getId()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        store = storeRepository.findAll().getFirst();
        store.setTaxRate(BigDecimal.valueOf(7));
        store.setPricesIncludeTax(true);
        name = "Report Pad Thai " + System.nanoTime();
        Category category = categoryRepository.save(Category.builder().store(store).name("Report cat " + System.nanoTime()).build());
        Station kitchen = stationRepository.save(Station.builder().store(store).name("Report Kitchen").type("kitchen").build());
        Ingredient noodles = ingredientRepository.save(Ingredient.builder().store(store).sku("R-N-" + System.nanoTime())
                .name("Report noodles " + System.nanoTime()).unit("g").reorderLevel(BigDecimal.ZERO).stockQty(10000)
                .costPerUnit(new BigDecimal("0.05")).build());
        padThai = productRepository.save(Product.builder().store(store).category(category).station(kitchen)
                .name(name).price(BigDecimal.valueOf(120)).imageUrl("x").build());
        padThai.replaceRecipe(List.of(new Product.RecipeLine(noodles, BigDecimal.valueOf(100))));
        em.flush();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /** a takeaway order for {@code qty} Pad Thai, paid in cash */
    private void sell(int qty, DiscountType discountType, BigDecimal discount) {
        var order = orderService.createOrder(new OrderRequest(store.getId(), OrderType.takeaway, null, null, null, null,
                List.of(new OrderLineRequest(padThai.getId(), qty, null, List.of())), discountType, discount, null), false);
        orderService.pay(order.id(), new PaymentRequest(PaymentMethod.cash, order.due(), null, null));
        em.flush();
        em.clear();
    }

    @Test
    void report_countsPaidOrders_andWorksOutGrossProfit() {
        ReportResponse before = reportService.report(store.getId(), ReportPeriod.today);
        sell(2, null, null);
        sell(1, DiscountType.percent, BigDecimal.TEN);
        ReportResponse after = reportService.report(store.getId(), ReportPeriod.today);

        // 240 + (120 − 12)
        assertEquals(new BigDecimal("348.00"), after.summary().gross().subtract(before.summary().gross()));
        assertEquals(2, after.summary().orders() - before.summary().orders());
        assertEquals(new BigDecimal("12.00"), after.profit().discounts().subtract(before.profit().discounts()));
        assertEquals(new BigDecimal("15.00"), after.profit().cost().subtract(before.profit().cost()));

        ReportResponse.ProductSales line = after.products().stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
        assertEquals(3, line.units());
        assertEquals(new BigDecimal("360.00"), line.revenue());
        ReportResponse.ProfitItem item = after.profitItems().stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
        assertEquals(new BigDecimal("336.45"), item.netSales()); // 360 without 7% VAT
        assertEquals(new BigDecimal("15.00"), item.cost());

        ReportResponse.ProfitOrder newest = after.profitOrders().getFirst();
        assertEquals("Takeaway", newest.type());
        assertEquals("10% off", newest.tag());

        // the 300 g of noodles used
        assertTrue(after.ingredientUsage().stream().anyMatch(u -> u.name().startsWith("Report noodles")
                && u.used().compareTo(BigDecimal.valueOf(300)) == 0 && u.cost().compareTo(new BigDecimal("15.00")) == 0));
        assertEquals(7, after.dailyTrend().labels().size());
        assertEquals(12, after.monthlyTrend().values().size());
        assertTrue(after.staff().stream().anyMatch(s -> s.orders() >= 2));
    }

    @Test
    void dashboard_showsTodaysSales_popularItems_andRecentOrders() {
        DashboardResponse before = reportService.dashboard(store.getId());
        sell(3, null, null);
        DashboardResponse after = reportService.dashboard(store.getId());

        assertEquals(new BigDecimal("360.00"), after.todaySales().subtract(before.todaySales()));
        assertEquals(new BigDecimal("360.00"), after.monthRevenue().subtract(before.monthRevenue()));
        assertEquals(new BigDecimal("360.00"), after.week().total().subtract(before.week().total()));
        assertEquals(7, after.week().values().size());
        assertTrue(after.month().labels().size() >= 4);
        assertEquals(12, after.year().labels().size());
        assertTrue(after.popular().stream().anyMatch(p -> p.name().equals(name) && p.sold() == 3));
        assertEquals("paid", after.recentOrders().getFirst().status());
        assertEquals(new BigDecimal("360.00"), after.recentOrders().getFirst().amount());
        // the takeaway ticket went to the kitchen when it was paid
        assertEquals(1, after.pendingKitchen() - before.pendingKitchen());
    }

    @Test
    void changes_areNullWithNothingToCompare() {
        assertNull(ReportService.change(BigDecimal.TEN, BigDecimal.ZERO));
        assertEquals(50.0, ReportService.change(BigDecimal.valueOf(150), BigDecimal.valueOf(100)));
        assertEquals(-25.0, ReportService.change(BigDecimal.valueOf(75), BigDecimal.valueOf(100)));
    }
}
