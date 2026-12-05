package com.astronity.pos.order;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.kitchen.dto.KitchenTicketResponse;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.kitchen.service.KitchenTicketService;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.repository.ModifierRepository;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.order.dto.*;
import com.astronity.pos.order.enums.OrderItemStatus;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.order.enums.PaymentMethod;
import com.astronity.pos.order.exception.InvalidOrderException;
import com.astronity.pos.order.exception.PaymentException;
import com.astronity.pos.order.service.OrderService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.enums.DiningTableStatus;
import com.astronity.pos.table.exception.TableNotAvailableException;
import com.astronity.pos.table.repository.DiningTableRepository;
import com.astronity.pos.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The POS order flow against the real database (flowcharts 01, 02, 04, 11).
 * Every test runs in a transaction that is rolled back, so nothing is left behind.
 */
@SpringBootTest
@Transactional
class OrderFlowIntegrationTest {
    @Autowired OrderService orderService;
    @Autowired KitchenTicketService kitchenTicketService;
    @Autowired StoreRepository storeRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired StationRepository stationRepository;
    @Autowired ProductRepository productRepository;
    @Autowired IngredientRepository ingredientRepository;
    @Autowired ModifierRepository modifierRepository;
    @Autowired DiningTableRepository diningTableRepository;
    @Autowired CustomerRepository customerRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager em;

    Store store;
    Product padThai;   // kitchen, recipe: 100 g noodles
    Product icedTea;   // bar, bought-in, 10 in stock
    Modifier extraEgg; // +15, uses 1 egg
    Ingredient noodles;
    Ingredient eggs;
    DiningTable table;
    Customer customer;

    @BeforeEach
    void setUp() {
        var admin = userRepository.findByUsername("admin").orElseThrow();
        var jwt = Jwt.withTokenValue("test").header("alg", "none").subject("admin").claim("userId", admin.getId()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        store = storeRepository.findAll().getFirst();
        store.setTaxRate(BigDecimal.valueOf(7));
        store.setPricesIncludeTax(true);

        Category category = categoryRepository.save(Category.builder().store(store).name("Test mains " + System.nanoTime()).build());
        Station kitchen = stationRepository.save(Station.builder().store(store).name("Test Kitchen").type("kitchen").build());
        Station bar = stationRepository.save(Station.builder().store(store).name("Test Bar").type("bar").build());

        noodles = ingredientRepository.save(Ingredient.builder().store(store).sku("T-NOODLE-" + System.nanoTime())
                .name("Test noodles").unit("g").reorderLevel(BigDecimal.ZERO).stockQty(1000).costPerUnit(new BigDecimal("0.05")).build());
        eggs = ingredientRepository.save(Ingredient.builder().store(store).sku("T-EGG-" + System.nanoTime())
                .name("Test eggs").unit("pcs").reorderLevel(BigDecimal.ZERO).stockQty(30).costPerUnit(new BigDecimal("4.5")).build());

        extraEgg = modifierRepository.save(Modifier.builder().store(store).ingredient(eggs).name("Test extra egg")
                .priceDelta(BigDecimal.valueOf(15)).ingredientQty(BigDecimal.ONE).isAvailable(true).build());

        padThai = productRepository.save(Product.builder().store(store).category(category).station(kitchen)
                .name("Test Pad Thai").price(BigDecimal.valueOf(120)).imageUrl("x").build());
        padThai.replaceRecipe(List.of(new Product.RecipeLine(noodles, BigDecimal.valueOf(100))));
        padThai.replaceModifiers(List.of(extraEgg));

        icedTea = productRepository.save(Product.builder().store(store).category(category).station(bar)
                .name("Test Iced Tea").price(BigDecimal.valueOf(50)).costPrice(BigDecimal.valueOf(12))
                .trackStock(true).stockQty(10).imageUrl("x").build());

        table = diningTableRepository.save(DiningTable.builder().store(store).name("TT" + (System.nanoTime() % 100000))
                .section("main_hall").seat("4").status(DiningTableStatus.available).build());
        customer = customerRepository.save(Customer.builder().store(store).fullName("Test Customer")
                .phone("099-000-" + (1000 + System.nanoTime() % 9000)).totalSpent(BigDecimal.ZERO).build());
        em.flush();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private OrderRequest dineIn(List<OrderLineRequest> items) {
        return new OrderRequest(store.getId(), OrderType.dine_in, List.of(table.getId()), 2, customer.getId(),
                null, items, null, null, null);
    }

    private OrderLineRequest padThaiWithEgg(int qty) {
        return new OrderLineRequest(padThai.getId(), qty, "No peanuts", List.of(extraEgg.getId()));
    }

    private OrderLineRequest tea(int qty) {
        return new OrderLineRequest(icedTea.getId(), qty, null, List.of());
    }

    private OrderResponse reload(Long id) {
        em.flush();
        em.clear();
        return orderService.getOrderById(id);
    }

    @Test
    void dineIn_seatsTheTable_pricesFromTheProduct_andSendsOneTicketPerStation() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(padThaiWithEgg(2), tea(1))), true);
        order = reload(order.id());

        assertTrue(order.orderNo().startsWith("ORD-"));
        // (120 + 15) x 2 + 50; prices include 7% VAT
        assertEquals(new BigDecimal("320.00"), order.subtotal());
        assertEquals(new BigDecimal("320.00"), order.total());
        assertEquals(new BigDecimal("20.93"), order.taxAmount());
        assertEquals(2, order.tickets().size());
        assertTrue(order.items().stream().allMatch(i -> i.status() == OrderItemStatus.sent));
        assertEquals("Test extra egg", order.items().getFirst().modifiers().getFirst().name());
        assertEquals(DiningTableStatus.occupied, diningTableRepository.findById(table.getId()).orElseThrow().getStatus());

        // the table is taken now
        assertThrows(TableNotAvailableException.class,
                () -> orderService.createOrder(dineIn(List.of(tea(1))), false));
    }

    @Test
    void splitPayment_closesTheOrder_deductsStock_updatesTheCustomer_andFreesTheTable() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(padThaiWithEgg(2), tea(1))), true);

        Long id = order.id();
        OrderResponse part = orderService.pay(id, new PaymentRequest(PaymentMethod.cash, BigDecimal.valueOf(100), BigDecimal.valueOf(500), null));
        assertEquals(new BigDecimal("220.00"), part.due());
        assertEquals(new BigDecimal("400.00"), part.payments().getFirst().changeGiven());
        assertEquals(OrderStatus.open, part.status());

        assertThrows(PaymentException.class, () -> orderService.pay(
                id, new PaymentRequest(PaymentMethod.card, BigDecimal.valueOf(500), null, "x")));

        OrderResponse paid = orderService.pay(id, new PaymentRequest(PaymentMethod.card, BigDecimal.valueOf(220), null, "Visa 4821"));
        paid = reload(paid.id());

        assertEquals(OrderStatus.paid, paid.status());
        assertEquals("paid", paid.stage());
        assertTrue(paid.receipt().receiptNo().startsWith("INV-"));
        assertEquals(BigDecimal.ZERO.setScale(2), paid.due());
        // 2 x 100 g noodles, 2 eggs, 1 iced tea
        assertEquals(800, ingredientRepository.findById(noodles.getId()).orElseThrow().getStockQty());
        assertEquals(28, ingredientRepository.findById(eggs.getId()).orElseThrow().getStockQty());
        assertEquals(9, productRepository.findById(icedTea.getId()).orElseThrow().getStockQty());
        Customer c = customerRepository.findById(customer.getId()).orElseThrow();
        assertEquals(new BigDecimal("320.00"), c.getTotalSpent());
        assertNotNull(c.getLastVisitAt());
        assertEquals(DiningTableStatus.available, diningTableRepository.findById(table.getId()).orElseThrow().getStatus());
    }

    @Test
    void refund_isANegativePayment_andCanNotExceedWhatWasPaid() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(tea(2))), true);
        orderService.pay(order.id(), new PaymentRequest(PaymentMethod.cash, BigDecimal.valueOf(100), null, null));

        OrderResponse refunded = orderService.refund(order.id(),
                new RefundRequest(BigDecimal.valueOf(50), PaymentMethod.cash, "Item missing", "one tea not served"));
        assertEquals("part_refunded", refunded.stage());
        assertEquals(new BigDecimal("-50.00"), refunded.payments().getLast().amount());
        assertEquals("Item missing", reload(order.id()).payments().getLast().reason());
        assertEquals(new BigDecimal("50.00"), customerRepository.findById(customer.getId()).orElseThrow().getTotalSpent());

        assertThrows(PaymentException.class, () -> orderService.refund(order.id(),
                new RefundRequest(BigDecimal.valueOf(60), PaymentMethod.cash, "Other", null)));
        assertEquals("refunded", orderService.refund(order.id(),
                new RefundRequest(BigDecimal.valueOf(50), PaymentMethod.cash, "Other", null)).stage());
    }

    @Test
    void takeaway_isPaidFirst_thenSent_withAPickupNumber() {
        var request = new OrderRequest(store.getId(), OrderType.takeaway, null, null, null, null,
                List.of(tea(1)), null, null, null);
        assertThrows(InvalidOrderException.class, () -> orderService.createOrder(request, true));

        OrderResponse order = orderService.createOrder(request, false);
        assertTrue(order.pickupNo().startsWith("A-"));
        assertTrue(order.tickets().isEmpty());

        OrderResponse paid = reload(orderService.pay(order.id(),
                new PaymentRequest(PaymentMethod.promptpay, BigDecimal.valueOf(50), null, "PP-1")).id());
        assertEquals(1, paid.tickets().size());
    }

    @Test
    void void_removesAnUnsentItem_andCrossesOutASentOne() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(tea(1))), true);
        // a second round, not sent yet
        order = orderService.updateOrder(order.id(), dineIn(List.of(padThaiWithEgg(1))), false);
        assertEquals(2, order.items().size());
        assertEquals(new BigDecimal("185.00"), order.total());

        Long sentId = order.items().getFirst().id();
        Long pendingId = order.items().getLast().id();
        orderService.voidItem(order.id(), pendingId, new VoidRequest("Customer changed mind"));
        OrderResponse after = reload(orderService.voidItem(order.id(), sentId, new VoidRequest("Spilled")).id());

        assertEquals(1, after.items().size());
        assertEquals(OrderItemStatus.void_, after.items().getFirst().status());
        assertEquals("Spilled", after.items().getFirst().voidReason());
        assertEquals(new BigDecimal("0.00"), after.total());
        assertTrue(after.tickets().getFirst().items().getFirst().isVoid());
    }

    @Test
    void voidOrder_cancelsAnUnpaidOrder_andFreesTheTable() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(tea(1))), true);
        OrderResponse voided = reload(orderService.voidOrder(order.id(), new VoidRequest("Walked out")).id());

        assertEquals("voided", voided.stage());
        assertEquals(DiningTableStatus.available, diningTableRepository.findById(table.getId()).orElseThrow().getStatus());
    }

    @Test
    void list_findsOrdersByTableName_andSplitsOpenFromCompleted() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(tea(1))), true);
        em.flush();

        var open = orderService.getOrders(store.getId(), OrderType.dine_in, "open", table.getName(), PageRequest.of(0, 20));
        assertEquals(List.of(order.id()), open.getContent().stream().map(OrderSummaryResponse::id).toList());
        assertEquals(1, open.getContent().getFirst().itemCount());

        var completed = orderService.getOrders(store.getId(), null, "completed", table.getName(), PageRequest.of(0, 20));
        assertTrue(completed.isEmpty());
    }

    @Test
    void holdAndResume() {
        var request = new OrderRequest(store.getId(), OrderType.takeaway, null, null, null, null,
                List.of(tea(1)), null, null, null);
        OrderResponse order = orderService.createOrder(request, false);

        assertEquals("held", orderService.hold(order.id()).stage());
        assertEquals(OrderStatus.open, orderService.resume(order.id()).status());
    }

    // ---------- Kitchen Display (flowchart 03) ----------

    private List<KitchenTicketResponse> boardFor(Long orderId) {
        em.flush();
        em.clear();
        return kitchenTicketService.getBoard(store.getId(), null).stream()
                .filter(t -> t.orderId().equals(orderId)).toList();
    }

    @Test
    void kitchen_showsTheTicketsWithTheTable_andServingThemAllServesTheOrder() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(padThaiWithEgg(1), tea(1))), true);

        List<KitchenTicketResponse> board = boardFor(order.id());
        assertEquals(2, board.size());
        assertEquals(table.getName(), board.getFirst().ref());
        KitchenTicketResponse food = board.stream().filter(t -> t.stationName().equals("Test Kitchen")).findFirst().orElseThrow();
        assertEquals(List.of("Test extra egg"), food.items().getFirst().modifiers());
        assertEquals("No peanuts", food.items().getFirst().note());

        KitchenTicketResponse started = kitchenTicketService.moveTo(food.id(), TicketStatus.preparing);
        assertNotNull(started.startedAt());
        assertEquals("preparing", reload(order.id()).stage());

        for (KitchenTicketResponse t : board) {
            kitchenTicketService.moveTo(t.id(), TicketStatus.served);
        }
        OrderResponse served = reload(order.id());
        assertEquals(OrderStatus.served, served.status());
        assertEquals("served", served.stage());

        // sending more puts it back in progress
        OrderResponse more = orderService.updateOrder(order.id(), dineIn(List.of(tea(1))), true);
        assertEquals(OrderStatus.open, more.status());
    }

    @Test
    void kitchen_priorityTicketsComeFirst_andPaidTakeawayIsCompletedWhenServed() {
        var takeaway = new OrderRequest(store.getId(), OrderType.takeaway, null, null, null, null,
                List.of(tea(1)), null, null, null);
        OrderResponse first = orderService.createOrder(takeaway, false);
        orderService.pay(first.id(), new PaymentRequest(PaymentMethod.cash, BigDecimal.valueOf(50), null, null));
        OrderResponse second = orderService.createOrder(takeaway, false);
        orderService.pay(second.id(), new PaymentRequest(PaymentMethod.cash, BigDecimal.valueOf(50), null, null));

        Long secondTicket = boardFor(second.id()).getFirst().id();
        kitchenTicketService.setPriority(secondTicket, true);
        em.flush();
        em.clear();
        List<Long> order = kitchenTicketService.getBoard(store.getId(), null).stream().map(KitchenTicketResponse::id).toList();
        assertTrue(order.indexOf(secondTicket) < order.indexOf(boardFor(first.id()).getFirst().id()));

        kitchenTicketService.moveTo(secondTicket, TicketStatus.served);
        assertEquals(OrderStatus.completed, reload(second.id()).status());
    }

    @Test
    void kitchen_hidesTicketsOfVoidedOrders() {
        OrderResponse order = orderService.createOrder(dineIn(List.of(tea(1))), true);
        orderService.voidOrder(order.id(), new VoidRequest("Walked out"));
        assertTrue(boardFor(order.id()).isEmpty());
    }
}
