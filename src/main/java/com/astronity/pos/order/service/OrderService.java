package com.astronity.pos.order.service;

import com.astronity.pos.order.dto.*;
import com.astronity.pos.order.enums.OrderType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    /** tab: "open" (not paid yet) or "completed" (paid, refunded, voided); null = all */
    Page<OrderSummaryResponse> getOrders(Long storeId, OrderType type, String tab, String search, Pageable pageable);
    OrderResponse getOrderById(Long id);

    /** send = also send the new items to the kitchen / bar */
    OrderResponse createOrder(OrderRequest request, boolean send);
    OrderResponse updateOrder(Long id, OrderRequest request, boolean send);
    OrderResponse sendToKitchen(Long id);
    OrderResponse hold(Long id);
    OrderResponse resume(Long id);
    /** the guests asked for the bill: their tables turn Billing */
    OrderResponse requestBill(Long id);

    OrderResponse pay(Long id, PaymentRequest request);
    OrderResponse voidItem(Long id, Long itemId, VoidRequest request);
    OrderResponse voidOrder(Long id, VoidRequest request);
    OrderResponse refund(Long id, RefundRequest request);
}
