package com.astronity.pos.order.service.impl;

import com.astronity.pos.common.audit.AuditAction;
import com.astronity.pos.common.audit.AuditLogger;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.common.security.Permissions;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.inventory.entity.RecipeItem;
import com.astronity.pos.inventory.service.StockLedger;
import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.entity.KitchenTicketItem;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.repository.KitchenTicketRepository;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.exception.ProductNotFoundException;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.order.dto.*;
import com.astronity.pos.order.entity.*;
import com.astronity.pos.order.enums.*;
import com.astronity.pos.order.exception.*;
import com.astronity.pos.order.mapper.OrderMapper;
import com.astronity.pos.order.repository.*;
import com.astronity.pos.order.service.OrderCalculator;
import com.astronity.pos.order.service.OrderService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.enums.DiningTableStatus;
import com.astronity.pos.table.exception.DiningTableNotFoundException;
import com.astronity.pos.table.exception.TableNotAvailableException;
import com.astronity.pos.table.repository.DiningTableRepository;
import com.astronity.pos.user.entity.User;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private static final Set<OrderStatus> CLOSED = EnumSet.of(OrderStatus.paid, OrderStatus.completed, OrderStatus.cancel);
    private static final int COST_SCALE = 4;

    private final StoreRepository storeRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final DiningTableRepository diningTableRepository;
    private final OrderRepository orderRepository;
    private final OrderDeliveryRepository orderDeliveryRepository;
    private final OrderSequenceRepository orderSequenceRepository;
    private final ReceiptRepository receiptRepository;
    private final KitchenTicketRepository kitchenTicketRepository;
    private final OrderCalculator orderCalculator;
    private final StockLedger stockLedger;
    private final CurrentUser currentUser;
    private final Permissions permissions;
    private final AuditLogger auditLogger;
    private final OrderMapper orderMapper;

    // =================== Reading ===================

    @Override
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> getOrders(Long storeId, OrderType type, String tab, String search, Pageable pageable) {
        Specification<Order> spec = (root, query, cb) -> cb.equal(root.get("store").get("id"), storeId);
        if (type != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("orderType"), type));
        }
        if ("open".equals(tab)) {
            spec = spec.and((root, query, cb) -> root.get("status").in(OrderRepository.UNPAID));
        } else if ("completed".equals(tab)) {
            spec = spec.and((root, query, cb) -> root.get("status").in(CLOSED));
        }
        // an order merged into another one has no items left; it isn't shown on its own
        spec = spec.and((root, query, cb) -> cb.or(
                cb.notEqual(root.get("status"), OrderStatus.cancel),
                cb.isNotEmpty(root.get("items"))));
        String q = search == null || search.isBlank() ? null : "%" + search.trim().toLowerCase() + "%";
        if (q != null) {
            spec = spec.and((root, query, cb) -> {
                query.distinct(true);
                var customer = root.join("customer", JoinType.LEFT);
                var tables = root.join("tables", JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(root.get("orderNo")), q),
                        cb.like(cb.lower(root.get("pickupNo")), q),
                        cb.like(cb.lower(customer.get("fullName")), q),
                        cb.like(cb.lower(tables.get("name")), q));
            });
        }
        return orderRepository.findAll(spec, pageable).map(orderMapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        return response(find(id));
    }

    // =================== Creating and editing ===================

    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request, boolean send) {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        User cashier = currentUser.load();

        if (request.items().isEmpty() && request.orderType() != OrderType.dine_in) {
            throw new InvalidOrderException("Add at least one item");
        }
        requireDiscountPermission(store.getId(), request, null);

        Order order = Order.builder()
                .store(store)
                .orderType(request.orderType())
                .status(OrderStatus.open)
                .user(cashier)
                .guests(request.guests())
                .customer(customer(store, request.customerId()))
                .discountType(request.discountType())
                .discountValue(discountValue(request))
                .taxRate(store.getTaxRate() == null ? BigDecimal.ZERO : store.getTaxRate())
                .note(blankToNull(request.note()))
                .build();

        if (request.orderType() == OrderType.dine_in) {
            seat(order, store, request.tableIds());
        } else if (request.orderType() == OrderType.delivery && request.delivery() == null) {
            throw new InvalidOrderException("A delivery order needs an address");
        }
        for (OrderLineRequest line : request.items()) {
            order.getItems().add(line(order, store, line));
        }
        orderCalculator.total(order, pricesIncludeTax(store));

        orderRepository.saveAndFlush(order);
        order.setOrderNo(String.format("ORD-%04d", order.getId()));
        if (request.orderType() == OrderType.takeaway) {
            order.setPickupNo("A-" + nextNumber(store, "pickup"));
        } else if (request.orderType() == OrderType.delivery) {
            order.setPickupNo("D-" + nextNumber(store, "delivery"));
            saveDelivery(order, request.delivery());
        }

        if (send) {
            requireSendable(order);
            send(order);
        }
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrder(Long id, OrderRequest request, boolean send) {
        Order order = find(id);
        requireOpen(order, "it can't be edited");
        Store store = order.getStore();
        requireDiscountPermission(store.getId(), request, order);

        order.setCustomer(customer(store, request.customerId()));
        order.setGuests(request.guests());
        order.setDiscountType(request.discountType());
        order.setDiscountValue(discountValue(request));
        order.setNote(blankToNull(request.note()));
        if (order.getOrderType() == OrderType.delivery && request.delivery() != null) {
            saveDelivery(order, request.delivery());
        }

        // the cart replaces the lines not sent yet; sent lines can only be voided
        order.getItems().removeIf(i -> i.getStatus() == OrderItemStatus.pending);
        for (OrderLineRequest line : request.items()) {
            order.getItems().add(line(order, store, line));
        }
        orderCalculator.total(order, pricesIncludeTax(store));
        if (order.paidAmount().compareTo(order.getTotal()) > 0) {
            throw new InvalidOrderException("More has been paid than the new total");
        }
        orderRepository.flush();

        if (send) {
            requireSendable(order);
            send(order);
        }
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse sendToKitchen(Long id) {
        Order order = find(id);
        requireOpen(order, "it can't be sent");
        requireSendable(order);
        send(order);
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse hold(Long id) {
        Order order = find(id);
        if (order.getStatus() != OrderStatus.open) {
            throw new InvalidOrderException("Only an open order can be put on hold");
        }
        order.setStatus(OrderStatus.held);
        order.setHeldAt(LocalDateTime.now());
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse resume(Long id) {
        Order order = find(id);
        if (order.getStatus() != OrderStatus.held) {
            throw new InvalidOrderException("This order isn't on hold");
        }
        order.setStatus(OrderStatus.open);
        order.setHeldAt(null);
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse requestBill(Long id) {
        Order order = find(id);
        requireOpen(order, "the bill was already paid");
        for (DiningTable t : order.getTables()) {
            t.setStatus(DiningTableStatus.billing);
        }
        return response(order);
    }

    // =================== Money ===================

    @Override
    @Transactional
    public OrderResponse pay(Long id, PaymentRequest request) {
        Order order = find(id);
        requireOpen(order, "it is already paid");
        if (order.activeItems().isEmpty()) {
            throw new InvalidOrderException("There is nothing to pay for");
        }
        BigDecimal due = order.dueAmount();
        BigDecimal amount = money(request.amount());
        if (amount.compareTo(due) > 0) {
            throw new PaymentException("PAYMENT_TOO_MUCH", "Only " + due + " is left to pay");
        }

        BigDecimal received = BigDecimal.ZERO;
        BigDecimal change = BigDecimal.ZERO;
        if (request.method() == PaymentMethod.cash) {
            // nothing typed = the exact amount
            received = request.cashReceived() == null ? amount : money(request.cashReceived());
            if (received.compareTo(amount) < 0) {
                throw new PaymentException("CASH_TOO_LITTLE", "Cash received is less than the amount");
            }
            change = received.subtract(amount);
        }
        User cashier = currentUser.load();
        order.getPayments().add(Payment.builder()
                .order(order)
                .method(request.method())
                .amount(amount)
                .cashReceived(received)
                .changeGiven(change)
                .transactionRef(request.method() == PaymentMethod.cash ? null : blankToNull(request.transactionRef()))
                .user(cashier)
                .build());

        if (order.dueAmount().signum() == 0) {
            completePayment(order, cashier);
        }
        orderRepository.flush();
        return response(order);
    }

    /** paid in full: receipt, stock, customer totals, tables, and the kitchen (flowcharts 01, 02, 04) */
    private void completePayment(Order order, User cashier) {
        order.setStatus(OrderStatus.paid);
        order.setClosedAt(LocalDateTime.now());
        order.setHeldAt(null);

        Receipt receipt = receiptRepository.saveAndFlush(Receipt.builder()
                .order(order).receiptNo("PENDING").issuedBy(cashier).build());
        receipt.setReceiptNo(String.format("INV-%04d", receipt.getId()));

        stockLedger.recordSale(order, cashier);

        Customer customer = order.getCustomer();
        if (customer != null) {
            BigDecimal spent = customer.getTotalSpent() == null ? BigDecimal.ZERO : customer.getTotalSpent();
            customer.setTotalSpent(spent.add(order.getTotal()));
            customer.setLastVisitAt(LocalDateTime.now());
        }
        for (DiningTable t : order.getTables()) {
            t.setStatus(DiningTableStatus.available);
            t.setReservedFor(null);
            t.setReservedCustomer(null);
        }
        // whatever wasn't made yet still has to be made; takeaway and delivery are sent now (flowchart 02)
        send(order);
    }

    @Override
    @Transactional
    public OrderResponse voidItem(Long id, Long itemId, VoidRequest request) {
        Order order = find(id);
        requireOpen(order, "refund it instead");
        permissions.require(order.getStore().getId(), Permissions.VOID);
        OrderItem item = order.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new InvalidOrderException("Item " + itemId + " isn't on this order"));
        if (item.isVoid()) {
            throw new InvalidOrderException("This item is already void");
        }
        if (item.getStatus() == OrderItemStatus.pending) {
            // not sent yet: just remove it (flowchart 11)
            order.getItems().remove(item);
        } else {
            // sent: kept for reports and crossed out on the ticket
            item.setStatus(OrderItemStatus.void_);
            item.setVoidReason(request.reason().trim());
            item.setVoidedBy(currentUser.reference());
            item.setVoidedAt(LocalDateTime.now());
        }
        orderCalculator.total(order, pricesIncludeTax(order.getStore()));
        if (order.paidAmount().compareTo(order.getTotal()) > 0) {
            throw new InvalidOrderException("More has been paid than the new total; refund instead");
        }
        auditLogger.record(currentUser.id(), AuditAction.void_item, "order", order.getId(), order.getOrderNo(), true,
                "Voided " + item.getProductName() + " ×" + item.getQty() + " (" + item.getLineTotal() + "). Reason: "
                        + request.reason().trim() + ".");
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse voidOrder(Long id, VoidRequest request) {
        Order order = find(id);
        requireOpen(order, "refund it instead");
        permissions.require(order.getStore().getId(), Permissions.VOID);
        if (order.paidAmount().signum() > 0) {
            throw new InvalidOrderException("Part of this order is paid; refund it instead");
        }
        User user = currentUser.reference();
        LocalDateTime now = LocalDateTime.now();
        for (OrderItem item : order.getItems()) {
            if (!item.isVoid()) {
                item.setStatus(OrderItemStatus.void_);
                item.setVoidReason(request.reason().trim());
                item.setVoidedBy(user);
                item.setVoidedAt(now);
            }
        }
        orderCalculator.total(order, pricesIncludeTax(order.getStore()));
        order.setStatus(OrderStatus.cancel);
        order.setClosedAt(now);
        order.setHeldAt(null);
        for (DiningTable t : order.getTables()) {
            t.setStatus(DiningTableStatus.available);
        }
        auditLogger.record(currentUser.id(), AuditAction.void_order, "order", order.getId(), order.getOrderNo(), true,
                "Voided the whole order. Reason: " + request.reason().trim() + ".");
        return response(order);
    }

    @Override
    @Transactional
    public OrderResponse refund(Long id, RefundRequest request) {
        Order order = find(id);
        permissions.require(order.getStore().getId(), Permissions.VOID);
        if (order.getStatus() != OrderStatus.paid && order.getStatus() != OrderStatus.completed) {
            throw new InvalidOrderException("Only a paid order can be refunded; void unpaid items instead");
        }
        BigDecimal refundable = order.paidAmount().subtract(order.refundedAmount());
        BigDecimal amount = money(request.amount());
        if (amount.compareTo(refundable) > 0) {
            throw new PaymentException("REFUND_TOO_MUCH", "At most " + refundable + " can be refunded");
        }
        // the signed-in user has the void permission, so they approve it themselves; a manager
        // signing in on the spot is the override (flowchart 12)
        User user = currentUser.load();
        order.getPayments().add(Payment.builder()
                .order(order)
                .method(request.method())
                .amount(amount.negate())
                .reason(request.reason().trim())
                .note(blankToNull(request.note()))
                .user(user)
                .approvedBy(user)
                .build());

        Customer customer = order.getCustomer();
        if (customer != null && customer.getTotalSpent() != null) {
            customer.setTotalSpent(customer.getTotalSpent().subtract(amount).max(BigDecimal.ZERO));
        }
        orderRepository.flush();
        auditLogger.record(user.getId(), AuditAction.refund, "order", order.getId(), order.getOrderNo(), true,
                "฿" + amount + " refunded by " + request.method() + ". Reason: " + request.reason().trim() + ".");
        return response(order);
    }

    // =================== Kitchen ===================

    /** one ticket per station for the lines not sent yet (flowchart 03) */
    private void send(Order order) {
        List<OrderItem> pending = order.getItems().stream()
                .filter(i -> i.getStatus() == OrderItemStatus.pending)
                .toList();
        if (pending.isEmpty()) {
            return;
        }
        orderRepository.flush(); // the lines need their ids for kitchen_ticket_items
        Map<Station, List<OrderItem>> byStation = new LinkedHashMap<>();
        for (OrderItem item : pending) {
            byStation.computeIfAbsent(item.getProduct().getStation(), s -> new ArrayList<>()).add(item);
        }
        for (var entry : byStation.entrySet()) {
            KitchenTicket ticket = kitchenTicketRepository.saveAndFlush(KitchenTicket.builder()
                    .order(order)
                    .station(entry.getKey())
                    .ticketNo("PENDING")
                    .build());
            ticket.setTicketNo(String.format("KOT-%04d", ticket.getId()));
            for (OrderItem item : entry.getValue()) {
                item.setStatus(OrderItemStatus.sent);
                item.setKitchenTicket(ticket);
                ticket.getItems().add(KitchenTicketItem.builder()
                        .id(new KitchenTicketItem.Id(ticket.getId(), item.getId()))
                        .ticket(ticket)
                        .orderItem(item)
                        .qty(BigDecimal.valueOf(item.getQty()))
                        .build());
            }
            order.getTickets().add(ticket);
        }
        // new items to make: a served order is back in progress
        if (order.getStatus() == OrderStatus.served) {
            order.setStatus(OrderStatus.open);
        }
        orderRepository.flush();
    }

    /** takeaway and delivery are paid first, then sent (flowchart 02) */
    private static void requireSendable(Order order) {
        if (order.getOrderType() != OrderType.dine_in && order.getStatus() != OrderStatus.paid) {
            throw new InvalidOrderException("Take payment first: takeaway and delivery orders are sent once paid");
        }
    }

    // =================== Building ===================

    /** a cart line, priced and costed from the product and its modifiers as they are now */
    private OrderItem line(Order order, Store store, OrderLineRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ProductNotFoundException(request.productId()));
        if (!product.getStore().getId().equals(store.getId())) {
            throw new ProductNotFoundException(request.productId());
        }
        if (!Boolean.TRUE.equals(product.getIsAvailable())) {
            throw new ProductUnavailableException(product.getName() + " is not available");
        }
        OrderItem item = OrderItem.builder()
                .store(store)
                .order(order)
                .product(product)
                .productName(product.getName())
                .unitPrice(product.getPrice())
                .unitCost(unitCost(product))
                .qty(request.qty())
                .note(blankToNull(request.note()))
                .lineTotal(BigDecimal.ZERO)
                .status(OrderItemStatus.pending)
                .build();

        List<Long> modifierIds = request.modifierIds() == null ? List.of() : request.modifierIds().stream().distinct().toList();
        for (Long modifierId : modifierIds) {
            Modifier modifier = product.getModifiers().stream().filter(m -> m.getId().equals(modifierId)).findFirst()
                    .orElseThrow(() -> new ProductUnavailableException(product.getName() + " doesn't offer modifier " + modifierId));
            if (!Boolean.TRUE.equals(modifier.getIsAvailable())) {
                throw new ProductUnavailableException(modifier.getName() + " is not available");
            }
            item.getModifiers().add(OrderItemModifier.builder()
                    .store(store)
                    .orderItem(item)
                    .modifier(modifier)
                    .name(modifier.getName())
                    .priceDelta(modifier.getPriceDelta())
                    .unitCost(modifierCost(modifier))
                    .build());
        }
        orderCalculator.priceLine(item);
        return item;
    }

    /** bought-in: its cost price; made to order: the recipe total; null when unknown (same as the Products screen) */
    static BigDecimal unitCost(Product product) {
        if (Boolean.TRUE.equals(product.getTrackStock())) {
            return product.getCostPrice();
        }
        if (product.getRecipe().isEmpty()) {
            return null;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (RecipeItem r : product.getRecipe()) {
            BigDecimal cost = r.getIngredient().getCostPerUnit() == null ? BigDecimal.ZERO : r.getIngredient().getCostPerUnit();
            total = total.add(r.getQty().multiply(cost));
        }
        return total.setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    /** the stock a modifier uses, per item; null when it uses none */
    static BigDecimal modifierCost(Modifier modifier) {
        if (modifier.getIngredient() == null || modifier.getIngredientQty() == null) {
            return null;
        }
        BigDecimal cost = modifier.getIngredient().getCostPerUnit() == null ? BigDecimal.ZERO : modifier.getIngredient().getCostPerUnit();
        return modifier.getIngredientQty().multiply(cost).setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    /** dine-in: the tables become Occupied and lose any reservation (the guests arrived, flowchart 07) */
    private void seat(Order order, Store store, List<Long> tableIds) {
        if (tableIds == null || tableIds.isEmpty()) {
            throw new InvalidOrderException("Pick a table for a dine-in order");
        }
        for (Long tableId : new LinkedHashSet<>(tableIds)) {
            DiningTable table = diningTableRepository.findById(tableId)
                    .orElseThrow(() -> new DiningTableNotFoundException(tableId));
            if (!table.getStore().getId().equals(store.getId())) {
                throw new DiningTableNotFoundException(tableId);
            }
            if (orderRepository.findSeatedAt(tableId, OrderRepository.UNPAID).isPresent()) {
                throw new TableNotAvailableException(table.getName());
            }
            table.setStatus(DiningTableStatus.occupied);
            table.setReservedFor(null);
            table.setReservedCustomer(null);
            order.getTables().add(table);
        }
    }

    private void saveDelivery(Order order, DeliveryRequest request) {
        OrderDelivery delivery = orderDeliveryRepository.findById(order.getId())
                .orElseGet(() -> OrderDelivery.builder().order(order).build());
        delivery.setRecipientName(blankToNull(request.recipientName()));
        delivery.setPhone(blankToNull(request.phone()));
        delivery.setAddress(request.address().trim());
        delivery.setNote(blankToNull(request.note()));
        orderDeliveryRepository.save(delivery);
    }

    private Customer customer(Store store, Long customerId) {
        if (customerId == null) {
            return null;
        }
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
        if (!customer.getStore().getId().equals(store.getId())) {
            throw new CustomerNotFoundException(customerId);
        }
        return customer;
    }

    private long nextNumber(Store store, String counter) {
        orderSequenceRepository.bump(store.getId(), counter);
        return orderSequenceRepository.lastNumber();
    }

    // =================== Helpers ===================

    private Order find(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    private OrderResponse response(Order order) {
        OrderDelivery delivery = order.getOrderType() == OrderType.delivery
                ? orderDeliveryRepository.findById(order.getId()).orElse(null) : null;
        Receipt receipt = receiptRepository.findFirstByOrderIdOrderByIdDesc(order.getId()).orElse(null);
        return orderMapper.toResponse(order, delivery, receipt);
    }

    /** a new or changed discount needs the discount permission */
    private void requireDiscountPermission(Long storeId, OrderRequest request, Order current) {
        BigDecimal value = discountValue(request);
        if (value.signum() == 0) {
            return;
        }
        boolean unchanged = current != null
                && current.getDiscountType() == request.discountType()
                && current.getDiscountValue().compareTo(value) == 0;
        if (!unchanged) {
            permissions.require(storeId, Permissions.DISCOUNT);
        }
    }

    private static void requireOpen(Order order, String what) {
        if (CLOSED.contains(order.getStatus())) {
            throw new OrderClosedException(order.getOrderNo(), what);
        }
    }

    private static boolean pricesIncludeTax(Store store) {
        return !Boolean.FALSE.equals(store.getPricesIncludeTax());
    }

    private static BigDecimal discountValue(OrderRequest request) {
        if (request.discountType() == null || request.discountValue() == null) {
            return BigDecimal.ZERO;
        }
        if (request.discountType() == DiscountType.percent && request.discountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new InvalidOrderException("A percentage discount can be at most 100%");
        }
        return money(request.discountValue());
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
