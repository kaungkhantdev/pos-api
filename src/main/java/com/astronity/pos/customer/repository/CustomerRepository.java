package com.astronity.pos.customer.repository;

import com.astronity.pos.customer.dto.CustomerOrderResponse;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.order.enums.OrderItemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    /** search by name, email, or phone digits ("0812" finds 081-234-5678) */
    @EntityGraph(attributePaths = "store")
    @Query(value = """
        SELECT c FROM Customer c
        WHERE c.store.id = :storeId
          AND (:search IS NULL
               OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
               OR (:digits IS NOT NULL
                   AND REPLACE(REPLACE(c.phone, '-', ''), ' ', '') LIKE CONCAT('%', :digits, '%')))
        """,
        countQuery = """
        SELECT count(c) FROM Customer c
        WHERE c.store.id = :storeId
          AND (:search IS NULL
               OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
               OR (:digits IS NOT NULL
                   AND REPLACE(REPLACE(c.phone, '-', ''), ' ', '') LIKE CONCAT('%', :digits, '%')))
        """)
    Page<Customer> searchCustomers(
            @Param("storeId") Long storeId,
            @Param("search") String search,
            @Param("digits") String digits,
            Pageable pageable
    );

    /** another customer of the store with the same phone, ignoring dashes and spaces */
    @Query("""
        SELECT CASE WHEN count(c) > 0 THEN true ELSE false END FROM Customer c
        WHERE c.store.id = :storeId
          AND REPLACE(REPLACE(c.phone, '-', ''), ' ', '') = :digits
          AND (:excludeId IS NULL OR c.id <> :excludeId)
        """)
    boolean existsPhone(@Param("storeId") Long storeId,
                        @Param("digits") String digits,
                        @Param("excludeId") Long excludeId);

    /** paid orders per customer, for the list */
    @Query("""
        SELECT o.customer.id, count(o) FROM Order o
        WHERE o.customer.id IN :ids
          AND o.status IN (com.astronity.pos.order.enums.OrderStatus.paid,
                           com.astronity.pos.order.enums.OrderStatus.completed)
        GROUP BY o.customer.id
        """)
    List<Object[]> countPaidOrders(@Param("ids") Collection<Long> ids);

    /** Purchase History: the customer's paid orders, newest first */
    @Query(value = """
        SELECT new com.astronity.pos.customer.dto.CustomerOrderResponse(
            o.id, o.orderNo, o.orderType,
            (SELECT coalesce(sum(i.qty), 0) FROM OrderItem i
              WHERE i.order = o AND i.status <> :voidStatus),
            o.total, o.closedAt)
        FROM Order o
        WHERE o.customer.id = :customerId
          AND o.status IN (com.astronity.pos.order.enums.OrderStatus.paid,
                           com.astronity.pos.order.enums.OrderStatus.completed)
        """,
        countQuery = """
        SELECT count(o) FROM Order o
        WHERE o.customer.id = :customerId
          AND o.status IN (com.astronity.pos.order.enums.OrderStatus.paid,
                           com.astronity.pos.order.enums.OrderStatus.completed)
        """)
    Page<CustomerOrderResponse> findPaidOrders(@Param("customerId") Long customerId,
                                               @Param("voidStatus") OrderItemStatus voidStatus,
                                               Pageable pageable);

    /** a deleted customer's past orders become walk-ins; their totals stay in the reports */
    @Modifying
    @Query("UPDATE Order o SET o.customer = null WHERE o.customer.id = :customerId")
    int detachOrders(@Param("customerId") Long customerId);
}
