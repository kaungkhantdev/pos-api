package com.astronity.pos.inventory.entity;

import com.astronity.pos.menu.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/** How much of one ingredient one product uses (recipe_items). Owned by {@link Product#getRecipe()}. */
@Entity
@Table(name = "recipe_items")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RecipeItem {
    @EmbeddedId
    @Builder.Default
    private RecipeItemId id = new RecipeItemId();

    @MapsId("productId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "product_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_recipe_items_product"
            )
    )
    private Product product;

    @MapsId("ingredientId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "ingredient_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_recipe_items_ingredient"
            )
    )
    private Ingredient ingredient;

    /** amount used per item sold, in the ingredient's unit */
    @Column(name = "qty", precision = 12, scale = 3, nullable = false)
    private BigDecimal qty;
}
