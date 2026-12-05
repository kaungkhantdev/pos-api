package com.astronity.pos.order.repository;

import com.astronity.pos.order.entity.OrderDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

/** keyed by the order id */
public interface OrderDeliveryRepository extends JpaRepository<OrderDelivery, Long> {
}
