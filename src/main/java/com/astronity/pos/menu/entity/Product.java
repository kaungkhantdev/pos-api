package com.astronity.pos.menu.entity;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.RecipeItem;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.*;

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

    /** null = no photo */
    @Column(columnDefinition = "TEXT")
    private String imageUrl;

    @Builder.Default
    @Column
    private Boolean isAvailable = true;

    @Builder.Default
    @Column
    private Boolean isFavorite = false;

    /** true = bought-in item with its own stock; false = made to order from {@link #recipe} */
    @Builder.Default
    @Column
    private Boolean trackStock = false;

    /** bought-in items only; changed together with a stock_movements row, never from the edit form */
    @Builder.Default
    @Column
    private Integer stockQty = 0;

    /** ingredients used per item sold (made-to-order items only) */
    @Builder.Default
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecipeItem> recipe = new ArrayList<>();

    /** modifiers the cashier can pick for this item */
    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "product_modifiers",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "modifier_id")
    )
    private Set<Modifier> modifiers = new LinkedHashSet<>();

    /** one recipe row: how much of an ingredient one item uses */
    public record RecipeLine(Ingredient ingredient, BigDecimal qty) {}

    /**
     * Makes the recipe exactly {@code lines}. A row for an ingredient that stays is updated in place:
     * removing and re-adding it would insert before the delete and break the (product, ingredient) key.
     */
    public void replaceRecipe(List<RecipeLine> lines) {
        Map<Long, RecipeLine> wanted = new LinkedHashMap<>();
        lines.forEach(line -> wanted.put(line.ingredient().getId(), line));

        recipe.removeIf(item -> !wanted.containsKey(item.getIngredient().getId()));
        for (RecipeLine line : wanted.values()) {
            recipe.stream()
                    .filter(item -> item.getIngredient().getId().equals(line.ingredient().getId()))
                    .findFirst()
                    .ifPresentOrElse(
                            item -> item.setQty(line.qty()),
                            () -> recipe.add(RecipeItem.builder()
                                    .product(this)
                                    .ingredient(line.ingredient())
                                    .qty(line.qty())
                                    .build()));
        }
    }

    public void replaceModifiers(Collection<Modifier> chosen) {
        modifiers.clear();
        modifiers.addAll(chosen);
    }
}
