package com.astronity.pos.kitchen.repository;

import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.order.enums.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface KitchenTicketRepository extends JpaRepository<KitchenTicket, Long> {
    /**
     * The board: every ticket still being worked on, plus the ones served since {@code servedSince}
     * (the Completed column). Tickets of cancelled orders are left out.
     */
    @EntityGraph(attributePaths = {"order", "station"})
    @Query("""
        SELECT t FROM KitchenTicket t
        WHERE t.order.store.id = :storeId
          AND (:stationId IS NULL OR t.station.id = :stationId)
          AND t.order.status <> :cancelled
          AND (t.status <> :served OR t.servedAt >= :servedSince)
        ORDER BY t.isPriority DESC, t.createdAt ASC, t.id ASC
        """)
    List<KitchenTicket> findBoard(@Param("storeId") Long storeId,
                                  @Param("stationId") Long stationId,
                                  @Param("servedSince") LocalDateTime servedSince,
                                  @Param("served") TicketStatus served,
                                  @Param("cancelled") OrderStatus cancelled);
}
