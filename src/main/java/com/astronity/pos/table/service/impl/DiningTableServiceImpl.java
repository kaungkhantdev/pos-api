package com.astronity.pos.table.service.impl;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.order.repository.OrderRepository;
import com.astronity.pos.order.service.OrderCalculator;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.dto.*;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.enums.DiningTableStatus;
import com.astronity.pos.table.exception.*;
import com.astronity.pos.table.mapper.DiningTableMapper;
import com.astronity.pos.table.repository.DiningTableRepository;
import com.astronity.pos.table.service.DiningTableService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DiningTableServiceImpl implements DiningTableService {
    private final DiningTableRepository diningTableRepository;
    private final StoreRepository storeRepository;
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final OrderCalculator orderCalculator;
    private final DiningTableMapper diningTableMapper;

    /** T2 before T10 */
    static final Comparator<DiningTable> TABLE_ORDER = Comparator
            .comparing((DiningTable t) -> t.getName().replaceAll("\\d", ""))
            .thenComparingLong(t -> {
                String digits = t.getName().replaceAll("\\D", "");
                return digits.isEmpty() ? 0 : Long.parseLong(digits.length() > 18 ? digits.substring(0, 18) : digits);
            })
            .thenComparing(DiningTable::getName);

    // ---------- Floor ----------

    @Override
    @Transactional(readOnly = true)
    public List<DiningTableResponse> getFloor(Long storeId) {
        if (!storeRepository.existsById(storeId)) {
            throw new StoreNotFoundException(storeId);
        }
        Map<Long, Order> seated = seatedOrders(storeId);
        return diningTableRepository.findByStoreIdOrderByNameAsc(storeId).stream()
                .sorted(TABLE_ORDER)
                .map(t -> diningTableMapper.toDiningTableResponse(t, seated.get(t.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DiningTableResponse getDiningTableById(Long id) {
        return response(find(id));
    }

    @Override
    @Transactional
    public DiningTableResponse createDiningTable(DiningTableRequest request) {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        String name = request.name().trim();
        if (diningTableRepository.existsName(store.getId(), name, null)) {
            throw new DuplicateTableNameException(name);
        }
        DiningTable table = DiningTable.builder()
                .store(store)
                .name(name)
                .section(request.section().name())
                .seat(String.valueOf(request.seats()))
                .status(DiningTableStatus.available)
                .posX(request.posX())
                .posY(request.posY())
                .build();
        return diningTableMapper.toDiningTableResponse(diningTableRepository.save(table), null);
    }

    @Override
    @Transactional
    public DiningTableResponse updateDiningTable(Long id, DiningTableRequest request) {
        DiningTable table = find(id);
        String name = request.name().trim();
        if (diningTableRepository.existsName(table.getStore().getId(), name, id)) {
            throw new DuplicateTableNameException(name);
        }
        // a table stays in its store; its status is changed by the table actions
        table.setName(name);
        table.setSection(request.section().name());
        table.setSeat(String.valueOf(request.seats()));
        table.setPosX(request.posX());
        table.setPosY(request.posY());
        return response(table);
    }

    @Override
    @Transactional
    public void deleteDiningTable(Long id) {
        DiningTable table = find(id);
        if (orderRepository.findSeatedAt(id, OrderRepository.UNPAID).isPresent()) {
            throw new TableHasOpenOrderException(table.getName());
        }
        // order_tables rows of past orders go with it (ON DELETE CASCADE)
        diningTableRepository.delete(table);
    }

    // ---------- Actions ----------

    @Override
    @Transactional
    public DiningTableResponse reserve(Long id, ReserveTableRequest request) {
        DiningTable table = find(id);
        if (table.getStatus() != DiningTableStatus.available) {
            throw new TableNotAvailableException(table.getName());
        }
        Customer customer = customerRepository.findById(request.customerId())
                .filter(c -> c.getStore().getId().equals(table.getStore().getId()))
                .orElseThrow(() -> new CustomerNotFoundException(request.customerId()));
        table.setReservedFor(request.reservedFor());
        table.setReservedCustomer(customer);
        table.setStatus(DiningTableStatus.reserved);
        return diningTableMapper.toDiningTableResponse(table, null);
    }

    @Override
    @Transactional
    public DiningTableResponse free(Long id) {
        DiningTable table = find(id);
        if (orderRepository.findSeatedAt(id, OrderRepository.UNPAID).isPresent()) {
            throw new TableHasOpenOrderException(table.getName());
        }
        clear(table);
        return diningTableMapper.toDiningTableResponse(table, null);
    }

    @Override
    @Transactional
    public List<DiningTableResponse> transfer(Long id, TransferTableRequest request) {
        DiningTable from = find(id);
        DiningTable to = find(request.toTableId());
        if (from.getId().equals(to.getId())) {
            throw new InvalidTableActionException("Pick a different table to move to");
        }
        if (!from.getStore().getId().equals(to.getStore().getId())) {
            throw new InvalidTableActionException("Both tables must be in the same store");
        }
        if (to.getStatus() != DiningTableStatus.available) {
            throw new TableNotAvailableException(to.getName());
        }
        Order order = orderRepository.findSeatedAt(from.getId(), OrderRepository.UNPAID)
                .orElseThrow(() -> new InvalidTableActionException("Nobody is seated at " + from.getName()));

        // only order_tables changes: items and tickets already sent stay the same (flowchart 06)
        order.getTables().remove(from);
        order.getTables().add(to);
        to.setStatus(from.getStatus() == DiningTableStatus.billing ? DiningTableStatus.billing : DiningTableStatus.occupied);
        clear(from);
        return List.of(
                diningTableMapper.toDiningTableResponse(from, null),
                diningTableMapper.toDiningTableResponse(to, order));
    }

    @Override
    @Transactional
    public List<DiningTableResponse> merge(Long storeId, MergeTablesRequest request) {
        List<Long> ids = request.tableIds().stream().distinct().toList();
        if (ids.size() < 2) {
            throw new InvalidTableActionException("Pick at least 2 different tables to merge");
        }
        List<DiningTable> tables = new ArrayList<>();
        for (Long id : ids) {
            DiningTable t = find(id);
            if (!t.getStore().getId().equals(storeId)) {
                throw new InvalidTableActionException("Table " + t.getName() + " is in another store");
            }
            tables.add(t);
        }
        Store store = tables.getFirst().getStore();

        // the first picked table with an order keeps the bill
        Map<Long, Order> orderOf = new LinkedHashMap<>();
        for (DiningTable t : tables) {
            orderRepository.findSeatedAt(t.getId(), OrderRepository.UNPAID).ifPresent(o -> orderOf.put(t.getId(), o));
        }
        Order host = orderOf.values().stream().findFirst()
                .orElseThrow(() -> new InvalidTableActionException("None of these tables has an order to merge into"));

        for (DiningTable t : tables) {
            Order other = orderOf.get(t.getId());
            if (other == null) {
                // an empty table joins the party
                if (t.getStatus() != DiningTableStatus.available && t.getStatus() != DiningTableStatus.reserved) {
                    throw new TableNotAvailableException(t.getName());
                }
                host.getTables().add(t);
            } else if (!other.getId().equals(host.getId())) {
                moveInto(other, host);
            }
        }
        // everyone sits at the merged tables until the bill is paid
        DiningTableStatus status = host.getTables().stream().anyMatch(t -> t.getStatus() == DiningTableStatus.billing)
                ? DiningTableStatus.billing : DiningTableStatus.occupied;
        for (DiningTable t : host.getTables()) {
            t.setReservedFor(null);
            t.setReservedCustomer(null);
            t.setStatus(status);
        }
        orderCalculator.total(host, Boolean.TRUE.equals(store.getPricesIncludeTax()));

        return host.getTables().stream().sorted(TABLE_ORDER)
                .map(t -> diningTableMapper.toDiningTableResponse(t, host))
                .toList();
    }

    /** the other order's items, tickets, payments, guests and tables move to the host; the empty order is cancelled */
    private void moveInto(Order other, Order host) {
        for (var item : List.copyOf(other.getItems())) {
            other.getItems().remove(item);
            item.setOrder(host);
            host.getItems().add(item);
        }
        for (var ticket : List.copyOf(other.getTickets())) {
            other.getTickets().remove(ticket);
            ticket.setOrder(host);
            host.getTickets().add(ticket);
        }
        for (var payment : List.copyOf(other.getPayments())) {
            other.getPayments().remove(payment);
            payment.setOrder(host);
            host.getPayments().add(payment);
        }
        if (other.getGuests() != null) {
            host.setGuests((host.getGuests() == null ? 0 : host.getGuests()) + other.getGuests());
        }
        if (host.getCustomer() == null) {
            host.setCustomer(other.getCustomer());
        }
        host.getTables().addAll(other.getTables());
        other.getTables().clear();
        other.setStatus(OrderStatus.cancel);
        other.setNote(joinNote(other.getNote(), "Merged into " + host.getOrderNo()));
        other.setSubtotal(BigDecimal.ZERO);
        other.setDiscountAmount(BigDecimal.ZERO);
        other.setTaxAmount(BigDecimal.ZERO);
        other.setTotal(BigDecimal.ZERO);
        other.setTotalCost(null);
        other.setClosedAt(LocalDateTime.now());
    }

    private static String joinNote(String note, String extra) {
        String joined = note == null || note.isBlank() ? extra : note + " · " + extra;
        return joined.length() > 255 ? joined.substring(0, 255) : joined;
    }

    // ---------- Helpers ----------

    private DiningTable find(Long id) {
        return diningTableRepository.findById(id).orElseThrow(() -> new DiningTableNotFoundException(id));
    }

    private DiningTableResponse response(DiningTable table) {
        Order order = orderRepository.findSeatedAt(table.getId(), OrderRepository.UNPAID).orElse(null);
        return diningTableMapper.toDiningTableResponse(table, order);
    }

    private Map<Long, Order> seatedOrders(Long storeId) {
        Map<Long, Order> byTable = new HashMap<>();
        for (Order o : orderRepository.findSeated(storeId, OrderRepository.UNPAID)) {
            if (o.getOrderType() != OrderType.dine_in) continue;
            for (DiningTable t : o.getTables()) {
                byTable.put(t.getId(), o);
            }
        }
        return byTable;
    }

    private static void clear(DiningTable table) {
        table.setStatus(DiningTableStatus.available);
        table.setReservedFor(null);
        table.setReservedCustomer(null);
    }
}
