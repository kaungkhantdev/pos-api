package com.astronity.pos.order.mapper;

import com.astronity.pos.order.dto.OrderResponse;
import com.astronity.pos.order.entity.Order;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {
    public OrderResponse toOrderResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getStore().getId(),
                order.getStore().getName(),
                order.getOrderType(),
                order.getStatus(),
                order.getDescription(),
                order.getCustomer().getId(),
                order.getCustomer().getFullName(),
                order.getUser().getId(),
                order.getUser().getName(),
                order.getGuests(),
                order.getSubtotal(),
                order.getTaxRate(),
                order.getTaxAmount(),
                order.getTotal(),
                order.getNote(),
                order.getOpenedAt(),
                order.getClosedAt()
        );
    }
}
