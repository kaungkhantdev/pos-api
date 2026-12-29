package com.astronity.pos.order.repository;

import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    /** not paid yet: these keep their tables occupied */
    Set<OrderStatus> UNPAID = Set.of(OrderStatus.open, OrderStatus.held, OrderStatus.served);

    /** the unpaid orders seated at the store's tables */
    @Query("""
        SELECT DISTINCT o FROM Order o JOIN FETCH o.tables
        WHERE o.store.id = :storeId AND o.status IN :statuses
        """)
    List<Order> findSeated(@Param("storeId") Long storeId, @Param("statuses") Collection<OrderStatus> statuses);

    /** the unpaid order at a table, if any */
    @Query("""
        SELECT o FROM Order o JOIN o.tables t
        WHERE t.id = :tableId AND o.status IN :statuses
        """)
    Optional<Order> findSeatedAt(@Param("tableId") Long tableId, @Param("statuses") Collection<OrderStatus> statuses);
}
