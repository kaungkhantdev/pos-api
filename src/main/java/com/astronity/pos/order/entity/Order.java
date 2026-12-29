package com.astronity.pos.order.entity;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.order.enums.DiscountType;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(
        name = "orders",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_orders_store_order_no",
                    columnNames = {"store_id", "order_no"}
            )
        },
        indexes = {
                @Index(
                        name = "idx_orders_store_status",
                        columnList = "store_id, status"
                ),
                @Index(
                        name = "idx_orders_store_opened_at",
                        columnList = "store_id, opened_at"
                ),
                @Index(
                        name = "idx_orders_store_pickup_no",
                        columnList = "store_id, pickup_no"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_orders_store"
            )
    )
    private Store store;

    /** e.g. ORD-1042; set right after the first insert, from the id */
    @Column(name = "order_no")
    private String orderNo;

    /** takeaway pickup number shown to the guest, e.g. A-232 (from order_sequences) */
    @Column(name = "pickup_no", length = 20)
    private String pickupNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderType orderType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "customer_id",
            foreignKey = @ForeignKey(
                    name = "fk_orders_customer"
            )
    )
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_orders_user"
            )
    )
    private User user;

    @Column()
    private Integer guests;

    @Builder.Default
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    /** null = no discount */
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 20)
    private DiscountType discountType;

    /** as entered by the cashier: 10 (= 10%) or 85 (= ฿85) */
    @Builder.Default
    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue = BigDecimal.ZERO;

    /** baht taken off the subtotal, capped at the subtotal */
    @Builder.Default
    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    /** copied from the store when the order is opened, e.g. 7.00 = 7% */
    @Builder.Default
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    /**
     * Sum of the items' line_cost (void items excluded), copied when sold.
     * Profit = subtotal - discountAmount (- taxAmount if prices include tax) - totalCost.
     * null = cost not recorded (orders from before V13): leave out of profit reports.
     */
    @Column(name = "total_cost", precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Column()
    private String note;

    @CreationTimestamp
    @Column(name = "opened_at", nullable = false, updatable = false)
    private LocalDateTime openedAt;

    /** set by Hold on the POS, cleared when the order is resumed */
    @Column(name = "held_at")
    private LocalDateTime heldAt;

    /** set when the order is paid in full or cancelled */
    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    /** dine-in: the tables the party sits at (more than one after a merge) */
    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "order_tables",
            joinColumns = @JoinColumn(name = "order_id", foreignKey = @ForeignKey(name = "fk_order_tables_order")),
            inverseJoinColumns = @JoinColumn(name = "table_id", foreignKey = @ForeignKey(name = "fk_order_tables_table"))
    )
    @OrderBy("name")
    private Set<DiningTable> tables = new LinkedHashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<KitchenTicket> tickets = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<Payment> payments = new ArrayList<>();

    /** items that count towards the bill */
    public List<OrderItem> activeItems() {
        return items.stream().filter(i -> !i.isVoid()).toList();
    }

    /** money taken, refunds not subtracted */
    public BigDecimal paidAmount() {
        return payments.stream().map(Payment::getAmount).filter(a -> a.signum() > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** money given back, as a positive number */
    public BigDecimal refundedAmount() {
        return payments.stream().map(Payment::getAmount).filter(a -> a.signum() < 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add).negate();
    }

    /** what is still to pay; never negative (a refund doesn't make the order due again) */
    public BigDecimal dueAmount() {
        return total.subtract(paidAmount()).max(BigDecimal.ZERO);
    }
}
