package com.astronity.pos.order.entity;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

    @Column(nullable = false, unique = true)
    private String orderNo;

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

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column()
    private String note;

    @CreationTimestamp
    private LocalDateTime openedAt;

    @UpdateTimestamp
    private LocalDateTime closedAt;
}
