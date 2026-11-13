package com.astronity.pos.order.service.impl;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.order.dto.OrderRequest;
import com.astronity.pos.order.dto.OrderResponse;
import com.astronity.pos.order.entity.Order;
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
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final StoreRepository storeRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;

    @Override
    public OrderResponse createOrder(OrderRequest request) {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new CustomerNotFoundException(request.customerId()));
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));

        Order order = createOrderNo();
        order.setStore(store);
        order.setCustomer(customer);
        order.setUser(user);
        order.setOrderType(request.orderType());
        order.setStatus(request.orderStatus());
        order.setDescription(request.description());
        order.setGuests(request.guests());
        order.setSubtotal(request.subtotal());
        order.setTaxRate(request.taxRate());
        order.setTaxAmount(request.taxAmount());
        order.setTotal(request.total());
        order.setNote(request.note());
        orderRepository.save(order);

        return orderMapper.toOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrder(Long id, OrderRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new CustomerNotFoundException(request.customerId()));
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));

        order.setStore(store);
        order.setCustomer(customer);
        order.setUser(user);
        order.setStore(store);
        order.setCustomer(customer);
        order.setUser(user);
        order.setOrderType(request.orderType());
        order.setStatus(request.orderStatus());
        order.setDescription(request.description());
        order.setGuests(request.guests());
        order.setSubtotal(request.subtotal());
        order.setTaxRate(request.taxRate());
        order.setTaxAmount(request.taxAmount());
        order.setTotal(request.total());
        order.setNote(request.note());
        return orderMapper.toOrderResponse(order);
    }

    @Override
    public OrderResponse getOrderById(Long id) {
        return orderMapper.toOrderResponse(
                orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id))
        );
    }

    private Order createOrderNo()
    {
        Order order = Order.builder().build();
        orderRepository.saveAndFlush(order);

        String orderNo = String.format(
                "ORD-%s-%08d",
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern("yyyyMMdd")
                ),
                order.getId()
        );

        order.setOrderNo(orderNo);
        return order;
    }
}
