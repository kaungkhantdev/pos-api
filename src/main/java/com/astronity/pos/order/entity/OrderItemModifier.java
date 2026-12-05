package com.astronity.pos.order.entity;

import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/** A modifier chosen on an order line; name and price are copied when it is ordered. */
@Entity
@Table(name = "order_item_modifiers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderItemModifier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_modifiers_store"))
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_modifiers_order_item"))
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modifier_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_modifiers_modifier"))
    private Modifier modifier;

    @Column(columnDefinition = "TEXT")
    private String name;

    @Column(name = "price_delta", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceDelta;

    /** ingredient amount x ingredient cost, per item; null = no ingredient */
    @Column(name = "unit_cost", precision = 12, scale = 4)
    private BigDecimal unitCost;
}
