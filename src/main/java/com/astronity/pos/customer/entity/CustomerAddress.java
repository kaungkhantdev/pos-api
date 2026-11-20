package com.astronity.pos.customer.entity;

import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/** A customer's saved delivery address; the POS uses it to fill in "Deliver to". */
@Entity
@Table(
        name = "customer_addresses",
        indexes = {
                @Index(
                        name = "idx_customer_addresses_customer",
                        columnList = "customer_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerAddress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_customer_addresses_store"
            )
    )
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "customer_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_customer_addresses_customer"
            )
    )
    private Customer customer;

    /** e.g. Home, Office */
    @Column(length = 50)
    private String label;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String address;

    /** e.g. gate code, landmark */
    @Column()
    private String note;

    @Builder.Default
    @Column(name = "is_default", nullable = false)
    private Boolean isDefault = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
