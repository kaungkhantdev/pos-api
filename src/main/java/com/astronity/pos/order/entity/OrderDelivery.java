package com.astronity.pos.order.entity;

import com.astronity.pos.customer.entity.CustomerAddress;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Delivery details of a delivery order (one row per order, keyed by the order id).
 * A snapshot: editing or deleting the customer's saved address doesn't change past orders.
 */
@Entity
@Table(name = "order_deliveries")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderDelivery {
    @Id
    @Column(name = "order_id")
    private Long orderId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "order_id",
            foreignKey = @ForeignKey(
                    name = "fk_order_deliveries_order"
            )
    )
    private Order order;

    /** the saved address it was copied from, if any */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "customer_address_id",
            foreignKey = @ForeignKey(
                    name = "fk_order_deliveries_customer_address"
            )
    )
    private CustomerAddress customerAddress;

    @Column(name = "recipient_name")
    private String recipientName;

    @Column(length = 50)
    private String phone;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String address;

    /** for the rider */
    @Column()
    private String note;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
