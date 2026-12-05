package com.astronity.pos.kitchen.entity;

import com.astronity.pos.order.entity.OrderItem;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;

/** An order line on a kitchen ticket, with the quantity sent. */
@Entity
@Table(name = "kitchen_ticket_items")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class KitchenTicketItem {
    @EmbeddedId
    @Builder.Default
    private Id id = new Id();

    @MapsId("kitchenTicketId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kitchen_ticket_id", foreignKey = @ForeignKey(name = "fk_kitchen_ticket_items_ticket"))
    private KitchenTicket ticket;

    @MapsId("orderItemId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", foreignKey = @ForeignKey(name = "fk_kitchen_ticket_items_order_item"))
    private OrderItem orderItem;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal qty;

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Id implements Serializable {
        @Column(name = "kitchen_ticket_id")
        private Long kitchenTicketId;

        @Column(name = "order_item_id")
        private Long orderItemId;
    }
}
