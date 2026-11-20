package com.astronity.pos.menu.entity;

import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "products",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_products_store_sku",
                        columnNames = {"store_id", "sku"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_products_store_barcode",
                        columnList = "store_id, barcode"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            foreignKey = @ForeignKey(
                    name = "fk_products_store"
            )
    )
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "category_id",
            foreignKey = @ForeignKey(
                    name = "fk_products_category"
            )
    )
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "station_id",
            foreignKey = @ForeignKey(
                    name = "fk_products_station"
            )
    )
    private Station station;

    @Column()
    private String sku;

    @Column()
    private String barcode;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal price;

    /**
     * Cost of one unit for bought-in products (no recipe).
     * null = cost comes from recipe_items x ingredients.cost_per_unit.
     */
    @Column(name = "cost_price", precision = 12, scale = 4)
    private BigDecimal costPrice;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String imageUrl;

    @Column
    private Boolean isAvailable = true;

    @Column
    private Boolean isFavorite = false;

    @Column
    private Boolean trackStock = false;

    @Column
    private Integer stockQty = 0;
}
