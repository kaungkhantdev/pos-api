package com.astronity.pos.report.repository;

import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.enums.OrderItemStatus;
import com.astronity.pos.order.enums.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Sums for the Dashboard and Reports. "Paid" = status paid or completed, counted by closed_at (when it was paid);
 * each query takes [from, to).
 */
public interface ReportRepository extends Repository<Order, Long> {

    /** [count, sum(total)] */
    @Query("""
        SELECT count(o), coalesce(sum(o.total), 0) FROM Order o
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
        """)
    List<Object[]> sales(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                         @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** [count, sum(subtotal), sum(discount), sum(tax), sum(cost)] of orders whose cost is known */
    @Query("""
        SELECT count(o), coalesce(sum(o.subtotal), 0), coalesce(sum(o.discountAmount), 0),
               coalesce(sum(o.taxAmount), 0), coalesce(sum(o.totalCost), 0)
        FROM Order o
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
          AND o.totalCost IS NOT NULL
        """)
    List<Object[]> costedSales(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                               @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
        SELECT count(o) FROM Order o
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
          AND o.totalCost IS NULL
        """)
    long uncostedOrders(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                        @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** [closedAt, total] of each paid order, for the trend charts */
    @Query("""
        SELECT o.closedAt, o.total FROM Order o
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
        """)
    List<Object[]> salesTimes(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                              @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** [name, qty, line total, line cost] per menu item, best sellers first */
    @Query("""
        SELECT i.productName, sum(i.qty), coalesce(sum(i.lineTotal), 0), sum(i.lineCost)
        FROM OrderItem i JOIN i.order o
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
          AND i.status <> :voided
        GROUP BY i.productName
        ORDER BY sum(i.qty) DESC
        """)
    List<Object[]> productSales(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                                @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                @Param("voided") OrderItemStatus voided);

    /** [category name, qty] per category */
    @Query("""
        SELECT c.name, sum(i.qty)
        FROM OrderItem i JOIN i.order o JOIN i.product p JOIN p.category c
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
          AND i.status <> :voided
        GROUP BY c.name
        ORDER BY sum(i.qty) DESC
        """)
    List<Object[]> categorySales(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                                 @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                 @Param("voided") OrderItemStatus voided);

    /** [user id, name, orders, sales] per cashier */
    @Query("""
        SELECT u.id, u.name, count(o), coalesce(sum(o.total), 0)
        FROM Order o JOIN o.user u
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
        GROUP BY u.id, u.name
        ORDER BY sum(o.total) DESC
        """)
    List<Object[]> staffSales(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                              @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** [user id, role name] of the store's staff, for the staff report */
    @Query("SELECT ur.user.id, ur.role.name FROM UserRole ur WHERE ur.store.id = :storeId")
    List<Object[]> staffRoles(@Param("storeId") Long storeId);

    /** [name, unit, used (negative), cost] per ingredient, from the sale movements */
    @Query("""
        SELECT g.name, g.unit, sum(m.qtyChange), sum(m.qtyChange * coalesce(m.unitCost, 0))
        FROM StockMovement m JOIN m.ingredient g
        WHERE g.store.id = :storeId AND m.type = com.astronity.pos.inventory.enums.MovementType.sale
          AND m.createdAt >= :from AND m.createdAt < :to
        GROUP BY g.name, g.unit
        ORDER BY sum(m.qtyChange * coalesce(m.unitCost, 0)) ASC
        """)
    List<Object[]> ingredientUsage(@Param("storeId") Long storeId,
                                   @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** paid orders, newest first */
    @EntityGraph(attributePaths = {"tables", "customer"})
    @Query("""
        SELECT o FROM Order o
        WHERE o.store.id = :storeId AND o.status IN :paid AND o.closedAt >= :from AND o.closedAt < :to
        ORDER BY o.closedAt DESC, o.id DESC
        """)
    List<Order> paidOrders(@Param("storeId") Long storeId, @Param("paid") Collection<OrderStatus> paid,
                           @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    /** kitchen tickets queued or being made */
    @Query("""
        SELECT count(t) FROM KitchenTicket t
        WHERE t.order.store.id = :storeId AND t.order.status <> com.astronity.pos.order.enums.OrderStatus.cancel
          AND t.status IN (com.astronity.pos.kitchen.enums.TicketStatus.queued,
                           com.astronity.pos.kitchen.enums.TicketStatus.preparing)
        """)
    long pendingTickets(@Param("storeId") Long storeId);

    /** [occupied or billing, all] tables */
    @Query("""
        SELECT sum(CASE WHEN t.status IN (com.astronity.pos.table.enums.DiningTableStatus.occupied,
                                          com.astronity.pos.table.enums.DiningTableStatus.billing)
                        THEN 1 ELSE 0 END), count(t)
        FROM DiningTable t WHERE t.store.id = :storeId
        """)
    List<Object[]> tables(@Param("storeId") Long storeId);

    /** [name, sku, stock, unit] of ingredients at or below their reorder level, emptiest first */
    @Query("""
        SELECT g.name, g.sku, g.stockQty, g.unit FROM Ingredient g
        WHERE g.store.id = :storeId AND g.stockQty <= g.reorderLevel
        ORDER BY g.stockQty ASC
        """)
    List<Object[]> lowIngredients(@Param("storeId") Long storeId, Pageable pageable);

    /** [name, sku, stock] of bought-in products with at most {@code lowAt} left */
    @Query("""
        SELECT p.name, p.sku, p.stockQty FROM Product p
        WHERE p.store.id = :storeId AND p.trackStock = true AND p.stockQty <= :lowAt
        ORDER BY p.stockQty ASC
        """)
    List<Object[]> lowProducts(@Param("storeId") Long storeId, @Param("lowAt") int lowAt, Pageable pageable);
}
