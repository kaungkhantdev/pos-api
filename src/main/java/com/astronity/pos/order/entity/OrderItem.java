package com.astronity.pos.order.entity;

import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.order.converter.OrderItemStatusConverter;
import com.astronity.pos.order.enums.OrderItemStatus;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** One line of an order. Name, price and cost are copied from the product when it is ordered. */
@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_items_store"))
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_items_order"))
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_items_product"))
    private Product product;

    /** null until sent to the kitchen / bar */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kitchen_ticket_id", foreignKey = @ForeignKey(name = "fk_order_items_kitchen_ticket"))
    private KitchenTicket kitchenTicket;

    /** snapshot, modifiers not included */
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    /** snapshot: cost of one unit (recipe or cost price), modifiers not included; null = unknown */
    @Column(name = "unit_cost", precision = 12, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "product_name", columnDefinition = "TEXT")
    private String productName;

    @Column(nullable = false)
    private Integer qty;

    /** (unit price + modifiers) x qty */
    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    /** (unit cost + modifiers' cost) x qty; null = unknown */
    @Column(name = "line_cost", precision = 12, scale = 2)
    private BigDecimal lineCost;

    private String note;

    @Builder.Default
    @Convert(converter = OrderItemStatusConverter.class)
    @Column(nullable = false)
    private OrderItemStatus status = OrderItemStatus.pending;

    @Column(name = "void_reason")
    private String voidReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voided_by", foreignKey = @ForeignKey(name = "fk_order_items_voided_by"))
    private User voidedBy;

    @Column(name = "voided_at")
    private LocalDateTime voidedAt;

    @Builder.Default
    @OneToMany(mappedBy = "orderItem", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItemModifier> modifiers = new ArrayList<>();

    public boolean isVoid() {
        return status == OrderItemStatus.void_;
    }
}
