package com.astronity.pos.table.service.impl;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.entity.OrderItem;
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
import com.astronity.pos.table.enums.TableSection;
import com.astronity.pos.table.exception.*;
import com.astronity.pos.table.mapper.DiningTableMapper;
import com.astronity.pos.table.repository.DiningTableRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DiningTableServiceImplTest {
    @Mock
    private DiningTableRepository diningTableRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private OrderRepository orderRepository;

    private DiningTableServiceImpl service;
    private Store store;

    @BeforeEach
    public void setUp() {
        service = new DiningTableServiceImpl(
                diningTableRepository, storeRepository, customerRepository, orderRepository,
                new OrderCalculator(), new DiningTableMapper());
        store = Store.builder().id(1L).name("Main").taxRate(BigDecimal.valueOf(7)).pricesIncludeTax(true).build();
    }

    private DiningTable table(long id, String name, DiningTableStatus status) {
        return DiningTable.builder().id(id).store(store).name(name).section("main_hall").seat("4").status(status).build();
    }

    private Order order(long id, DiningTable table, int... prices) {
        Order order = Order.builder().id(id).store(store).orderNo("ORD-" + id).orderType(OrderType.dine_in)
                .status(OrderStatus.open).guests(2).taxRate(BigDecimal.valueOf(7)).build();
        order.getTables().add(table);
        for (int price : prices) {
            OrderItem item = OrderItem.builder().order(order).product(Product.builder().id(9L).build())
                    .productName("Item").qty(1).unitPrice(BigDecimal.valueOf(price))
                    .lineTotal(BigDecimal.valueOf(price)).lineCost(BigDecimal.ONE).build();
            order.getItems().add(item);
        }
        new OrderCalculator().total(order, true);
        return order;
    }

    // ---------- Add / edit / delete ----------

    @Test
    public void createDiningTable_savesSectionKeyAndSeats() {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(diningTableRepository.existsName(1L, "T16", null)).thenReturn(false);
        when(diningTableRepository.save(any(DiningTable.class))).thenAnswer(inv -> inv.getArgument(0));

        DiningTableResponse result = service.createDiningTable(
                new DiningTableRequest(1L, " T16 ", TableSection.terrace, 6, null, null));

        ArgumentCaptor<DiningTable> saved = ArgumentCaptor.forClass(DiningTable.class);
        verify(diningTableRepository).save(saved.capture());
        assertEquals("terrace", saved.getValue().getSection());
        assertEquals("6", saved.getValue().getSeat());
        assertEquals(DiningTableStatus.available, saved.getValue().getStatus());
        assertEquals(TableSection.terrace, result.section());
        assertEquals(6, result.seats());
    }

    @Test
    public void createDiningTable_rejectsATakenName() {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(diningTableRepository.existsName(1L, "T1", null)).thenReturn(true);
        assertThrows(DuplicateTableNameException.class, () -> service.createDiningTable(
                new DiningTableRequest(1L, "T1", TableSection.main_hall, 4, null, null)));
        verify(diningTableRepository, never()).save(any());
    }

    @Test
    public void createDiningTable_failNotFoundStore() {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(StoreNotFoundException.class, () -> service.createDiningTable(
                new DiningTableRequest(1L, "T1", TableSection.main_hall, 4, null, null)));
    }

    @Test
    public void deleteDiningTable_refusedWithAnUnpaidOrder() {
        DiningTable t1 = table(1, "T1", DiningTableStatus.occupied);
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(t1));
        when(orderRepository.findSeatedAt(1L, OrderRepository.UNPAID)).thenReturn(Optional.of(order(10, t1, 100)));

        assertThrows(TableHasOpenOrderException.class, () -> service.deleteDiningTable(1L));
        verify(diningTableRepository, never()).delete(any());
    }

    @Test
    public void deleteDiningTable_failNotFound() {
        when(diningTableRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(DiningTableNotFoundException.class, () -> service.deleteDiningTable(1L));
    }

    // ---------- Floor ----------

    @Test
    public void getFloor_showsTheOrderAtEachTable_inNaturalOrder() {
        DiningTable t10 = table(10, "T10", DiningTableStatus.available);
        DiningTable t2 = table(2, "T2", DiningTableStatus.occupied);
        when(storeRepository.existsById(1L)).thenReturn(true);
        when(diningTableRepository.findByStoreIdOrderByNameAsc(1L)).thenReturn(List.of(t10, t2));
        when(orderRepository.findSeated(1L, OrderRepository.UNPAID)).thenReturn(List.of(order(5, t2, 120, 80)));

        List<DiningTableResponse> floor = service.getFloor(1L);

        assertEquals(List.of("T2", "T10"), floor.stream().map(DiningTableResponse::name).toList());
        assertEquals(new BigDecimal("200.00"), floor.getFirst().openOrder().total());
        assertNull(floor.get(1).openOrder());
    }

    // ---------- Reserve / free ----------

    @Test
    public void reserve_holdsTheTableForTheCustomer() {
        DiningTable t1 = table(1, "T1", DiningTableStatus.available);
        Customer anong = Customer.builder().id(3L).store(store).fullName("Anong P.").build();
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(t1));
        when(customerRepository.findById(3L)).thenReturn(Optional.of(anong));
        LocalDateTime at = LocalDateTime.now().plusHours(2);

        DiningTableResponse result = service.reserve(1L, new ReserveTableRequest(at, 3L));

        assertEquals(DiningTableStatus.reserved, result.status());
        assertEquals("Anong P.", result.reservedCustomerName());
        assertEquals(at, result.reservedFor());
    }

    @Test
    public void reserve_refusedWhenTheTableIsTaken() {
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(table(1, "T1", DiningTableStatus.occupied)));
        assertThrows(TableNotAvailableException.class,
                () -> service.reserve(1L, new ReserveTableRequest(LocalDateTime.now().plusHours(1), 3L)));
    }

    @Test
    public void free_clearsAReservation() {
        DiningTable t1 = table(1, "T1", DiningTableStatus.reserved);
        t1.setReservedFor(LocalDateTime.now().plusHours(1));
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(t1));
        when(orderRepository.findSeatedAt(1L, OrderRepository.UNPAID)).thenReturn(Optional.empty());

        service.free(1L);

        assertEquals(DiningTableStatus.available, t1.getStatus());
        assertNull(t1.getReservedFor());
    }

    @Test
    public void free_refusedWhileTheBillIsUnpaid() {
        DiningTable t1 = table(1, "T1", DiningTableStatus.billing);
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(t1));
        when(orderRepository.findSeatedAt(1L, OrderRepository.UNPAID)).thenReturn(Optional.of(order(10, t1, 100)));

        assertThrows(TableHasOpenOrderException.class, () -> service.free(1L));
        assertEquals(DiningTableStatus.billing, t1.getStatus());
    }

    // ---------- Transfer ----------

    @Test
    public void transfer_movesOnlyTheTable() {
        DiningTable t1 = table(1, "T1", DiningTableStatus.occupied);
        DiningTable t2 = table(2, "T2", DiningTableStatus.available);
        Order order = order(10, t1, 100);
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(t1));
        when(diningTableRepository.findById(2L)).thenReturn(Optional.of(t2));
        when(orderRepository.findSeatedAt(1L, OrderRepository.UNPAID)).thenReturn(Optional.of(order));

        service.transfer(1L, new TransferTableRequest(2L));

        assertEquals(List.of(t2), List.copyOf(order.getTables()));
        assertEquals(DiningTableStatus.available, t1.getStatus());
        assertEquals(DiningTableStatus.occupied, t2.getStatus());
        assertEquals(1, order.getItems().size());
    }

    @Test
    public void transfer_refusedToATakenTable() {
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(table(1, "T1", DiningTableStatus.occupied)));
        when(diningTableRepository.findById(2L)).thenReturn(Optional.of(table(2, "T2", DiningTableStatus.occupied)));
        assertThrows(TableNotAvailableException.class, () -> service.transfer(1L, new TransferTableRequest(2L)));
    }

    // ---------- Merge ----------

    @Test
    public void merge_movesItemsOntoTheFirstOrderAndCancelsTheOther() {
        DiningTable t1 = table(1, "T1", DiningTableStatus.occupied);
        DiningTable t2 = table(2, "T2", DiningTableStatus.occupied);
        DiningTable t3 = table(3, "T3", DiningTableStatus.available);
        Order host = order(10, t1, 100);
        Order other = order(11, t2, 50, 30);
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(t1));
        when(diningTableRepository.findById(2L)).thenReturn(Optional.of(t2));
        when(diningTableRepository.findById(3L)).thenReturn(Optional.of(t3));
        when(orderRepository.findSeatedAt(eq(1L), any())).thenReturn(Optional.of(host));
        when(orderRepository.findSeatedAt(eq(2L), any())).thenReturn(Optional.of(other));
        when(orderRepository.findSeatedAt(eq(3L), any())).thenReturn(Optional.empty());

        List<DiningTableResponse> result = service.merge(1L, new MergeTablesRequest(List.of(1L, 2L, 3L)));

        assertEquals(3, host.getItems().size());
        assertEquals(new BigDecimal("180.00"), host.getTotal());
        assertEquals(4, host.getGuests());
        assertEquals(3, host.getTables().size());
        assertTrue(other.getItems().isEmpty());
        assertEquals(OrderStatus.cancel, other.getStatus());
        assertEquals(BigDecimal.ZERO, other.getTotal());
        assertTrue(result.stream().allMatch(t -> t.status() == DiningTableStatus.occupied));
        assertTrue(result.stream().allMatch(t -> t.openOrder().orderId() == 10L));
    }

    @Test
    public void merge_needsAnOrderToMergeInto() {
        when(diningTableRepository.findById(1L)).thenReturn(Optional.of(table(1, "T1", DiningTableStatus.available)));
        when(diningTableRepository.findById(2L)).thenReturn(Optional.of(table(2, "T2", DiningTableStatus.available)));
        when(orderRepository.findSeatedAt(any(), any())).thenReturn(Optional.empty());
        assertThrows(InvalidTableActionException.class,
                () -> service.merge(1L, new MergeTablesRequest(List.of(1L, 2L))));
    }
}
