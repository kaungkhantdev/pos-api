package com.astronity.pos.order.service.impl;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.order.dto.OrderRequest;
import com.astronity.pos.order.dto.OrderResponse;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.order.exception.OrderNotFoundException;
import com.astronity.pos.order.mapper.OrderMapper;
import com.astronity.pos.order.repository.OrderRepository;
import com.astronity.pos.order.service.OrderService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.exception.UserNotFoundException;
import com.astronity.pos.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrderServiceImplTest {
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrderRepository orderRepository;

    private OrderService orderService;
    private OrderRequest orderRequest;
    private OrderMapper orderMapper;
    private Order order;
    private Customer customer;
    private Store store;
    private User user;

    @BeforeEach
    public void setUp() {
        orderMapper = new OrderMapper();
        orderService = new OrderServiceImpl(
                storeRepository,
                customerRepository,
                userRepository,
                orderRepository,
                orderMapper
        );
        order = activeOrder();
        customer = activeCustomer();
        store = activeStore();
        user = activeUser();
        orderRequest = activeRequest();
    }

    @Test
    public void createOrder_failNotFoundStore()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> orderService.createOrder(orderRequest)
        );
    }

    @Test
    public void createOrder_failNotFoundCustomer()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(customerRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                CustomerNotFoundException.class,
                () -> orderService.createOrder(orderRequest)
        );
    }

    @Test
    public void createOrder_failNotFoundUser()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                UserNotFoundException.class,
                () -> orderService.createOrder(orderRequest)
        );
    }

    @Test
    public void createOrder_success()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> {
                    Order order = invocation.getArgument(0);
                    order.setId(1L);
                    return order;
                });

        when(orderRepository.save(any(Order.class))).thenAnswer(
                invocation -> invocation.getArgument(0)
        );

        OrderResponse result = orderService.createOrder(orderRequest);
        ArgumentCaptor<Order> orderArgumentCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderArgumentCaptor.capture());
        Order savedOrder = orderArgumentCaptor.getValue();

        assertNotNull(result);
        assertEquals(orderRequest.orderType(), savedOrder.getOrderType());
        assertEquals(orderRequest.orderStatus(), savedOrder.getStatus());
        assertSame(store, savedOrder.getStore());
        assertSame(customer, savedOrder.getCustomer());
        assertSame(user, savedOrder.getUser());

        // Verify generated order number
        String expectedOrderNo = String.format(
                "ORD-%s-%08d",
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")),
                1L
        );

        assertEquals(expectedOrderNo, savedOrder.getOrderNo());
    }

    @Test
    public void updateOrder_failNotFoundOrder()
    {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.updateOrder(1L, orderRequest)
        );
    }

    @Test
    public void updateOrder_success()
    {
        Order existingOrder = activeOrder();
        existingOrder.setOrderNo("123456");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        OrderResponse result = orderService.updateOrder(1L, orderRequest);

        assertEquals("123456", existingOrder.getOrderNo());
        assertEquals(orderRequest.orderType(), existingOrder.getOrderType());
        assertEquals(orderRequest.orderStatus(), existingOrder.getStatus());
        assertSame(store, existingOrder.getStore());
        assertSame(customer, existingOrder.getCustomer());
        assertSame(user, existingOrder.getUser());
    }

    private OrderRequest activeRequest()
    {
        return new OrderRequest(
                1L,
                OrderType.dine_in,
                OrderStatus.open,
                "testing",
                1L,
                1L,
                3,
                BigDecimal.valueOf(30),
                BigDecimal.valueOf(3),
                BigDecimal.valueOf(4),
                BigDecimal.valueOf(40),
                "testing"
        );
    }

    private Order activeOrder()
    {
        return Order.builder()
                .id(1L)
                .customer(customer)
                .store(store)
                .user(user)
                .description("description")
                .build();
    };

    private Customer activeCustomer()
    {
        return Customer.builder()
                .id(1L)
                .fullName("Testing")
                .build();
    };

    private Store activeStore()
    {
        return Store.builder()
                .id(1L)
                .name("Testing")
                .build();
    }

    private User activeUser()
    {
        return User.builder()
                .id(1L)
                .name("Testing")
                .build();
    }

}
