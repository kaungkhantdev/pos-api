package com.astronity.pos.inventory.entity;

import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "ingredients",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_ingredients_store_sku",
                        columnNames = {"store_id", "sku"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Ingredient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_ingredients_store"
            )
    )
    private Store store;

    @Column()
    private String sku;

    @Column()
    private String name;

    @Column(length = 50)
    private String unit;

    @Column(
            name = "reorder_level",
            precision = 12,
            scale = 3,
            nullable = false
    )
    private BigDecimal reorderLevel = BigDecimal.ZERO;

    @Column(
            name = "cost_per_unit",
            precision = 12,
            scale = 4,
            nullable = false
    )
    private BigDecimal costPerUnit = BigDecimal.ZERO;

    @Column(
            name = "stock_qty",
            nullable = false,
            columnDefinition = "INT DEFAULT 0"
    )
    private int stockQty = 0;
}
