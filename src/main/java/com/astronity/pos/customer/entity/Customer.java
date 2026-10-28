package com.astronity.pos.customer.entity;

import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_customers_store"
            )
    )
    private Store store;

    @Column(name = "full_name")
    private String fullName;

    @Column(columnDefinition = "TEXT")
    private String phone;

    @Column(columnDefinition = "email")
    private String email;

    @Column(
            name = "total_spent",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalSpent = BigDecimal.ZERO;

    @Column(name = "last_visit_at")
    private LocalDateTime lastVisitAt;
}
