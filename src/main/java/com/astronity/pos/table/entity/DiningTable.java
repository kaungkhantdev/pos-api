package com.astronity.pos.table.entity;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.table.enums.DiningTableStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "dining_tables",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_dining_tables_store_name",
                        columnNames = {"store_id", "name"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DiningTable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_dining_tables_store"
            )
    )
    private Store store;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String section;

    @Column(nullable = false)
    private String seat;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiningTableStatus status = DiningTableStatus.available;

    @Column(name = "reserved_for")
    private LocalDateTime reservedFor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "reserved_customer_id",
            foreignKey = @ForeignKey(
                    name = "fk_dining_tables_reserved_customer"
            )
    )
    private Customer reservedCustomer;

    @Column(name = "pos_x")
    private Integer posX;

    @Column(name = "pos_y")
    private Integer posY;
}
