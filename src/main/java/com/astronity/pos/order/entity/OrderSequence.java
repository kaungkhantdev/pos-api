package com.astronity.pos.order.entity;

import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Per-store, per-day counter, e.g. takeaway pickup numbers (A-1, A-2 …) that restart each day.
 *
 * Take the next number atomically in the same transaction as the order, not by
 * reading and saving this entity (two tills could get the same number). See the
 * upsert in V12__add_pos_order_flow.sql.
 */
@Entity
@Table(name = "order_sequences")
@Getter
@Setter
@NoArgsConstructor
public class OrderSequence {
    @EmbeddedId
    private OrderSequenceId id = new OrderSequenceId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("storeId")
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_order_sequences_store"
            )
    )
    private Store store;

    /** the last number handed out for this store, counter and day */
    @Column(name = "last_number", nullable = false)
    private int lastNumber;
}
