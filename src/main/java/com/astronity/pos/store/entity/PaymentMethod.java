package com.astronity.pos.store.entity;

import com.astronity.pos.store.enums.PaymentMethodCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "payment_methods",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_payment_methods_store_code",
                columnNames = {"store_id", "code"}
        )
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentMethod {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_payment_methods_store"
            )
    )
    private Store store;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethodCode code;

    @Column(name = "is_enabled", nullable = false)
    private boolean isEnabled = true;
}
