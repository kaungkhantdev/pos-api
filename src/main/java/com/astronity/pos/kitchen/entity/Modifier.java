package com.astronity.pos.kitchen.entity;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "modifiers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Modifier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_modifiers_store"
            )
    )
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "ingredient_id",
            foreignKey = @ForeignKey(
                    name = "fk_modifiers_ingredient"
            )
    )
    private Ingredient ingredient;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal priceDelta;

    /** only with an ingredient; NULL in the table otherwise */
    @Column(precision = 12, scale = 3)
    private BigDecimal ingredientQty;

    @Column(nullable = false)
    private Boolean isAvailable = false;
}
