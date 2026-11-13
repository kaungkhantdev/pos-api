package com.astronity.pos.order.service;

import com.astronity.pos.order.dto.OrderRequest;
import com.astronity.pos.order.dto.OrderResponse;

public interface OrderService {
    OrderResponse createOrder(OrderRequest request);
    OrderResponse updateOrder(Long id, OrderRequest request);
    OrderResponse getOrderById(Long id);
}
