package com.astronity.pos.order.repository;

import com.astronity.pos.order.entity.OrderSequence;
import com.astronity.pos.order.entity.OrderSequenceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Per-store, per-day counters (V12). The upsert and LAST_INSERT_ID() run on the same connection
 * inside the order's transaction, so two tills never get the same number.
 */
public interface OrderSequenceRepository extends JpaRepository<OrderSequence, OrderSequenceId> {
    @Modifying
    @Query(value = """
        INSERT INTO order_sequences (store_id, name, business_date, last_number)
        VALUES (:storeId, :name, CURRENT_DATE, LAST_INSERT_ID(1))
        ON DUPLICATE KEY UPDATE last_number = LAST_INSERT_ID(last_number + 1)
        """, nativeQuery = true)
    void bump(@Param("storeId") Long storeId, @Param("name") String name);

    @Query(value = "SELECT LAST_INSERT_ID()", nativeQuery = true)
    long lastNumber();
}
