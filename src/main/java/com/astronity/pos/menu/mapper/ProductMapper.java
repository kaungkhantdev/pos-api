package com.astronity.pos.menu.mapper;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.RecipeItem;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.menu.dto.ProductResponse;
import com.astronity.pos.menu.dto.ProductResponse.ProductModifierResponse;
import com.astronity.pos.menu.dto.ProductResponse.RecipeItemResponse;
import com.astronity.pos.menu.entity.Product;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@Component
public class ProductMapper {
    /** same scale as products.cost_price / ingredients.cost_per_unit */
    private static final int COST_SCALE = 4;

    public ProductResponse toProductResponse(Product product) {
        List<RecipeItemResponse> recipe = product.getRecipe().stream()
                .map(ProductMapper::toRecipeItemResponse)
                .sorted(Comparator.comparing(RecipeItemResponse::ingredientName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        List<ProductModifierResponse> modifiers = product.getModifiers().stream()
                .sorted(Comparator.comparing(Modifier::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(m -> new ProductModifierResponse(m.getId(), m.getName(), m.getPriceDelta(), m.getIsAvailable()))
                .toList();

        return new ProductResponse(
                product.getId(),
                product.getStore().getId(),
                product.getStore().getName(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getStation().getId(),
                product.getStation().getName(),
                product.getSku(),
                product.getBarcode(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCostPrice(),
                unitCost(product, recipe),
                product.getImageUrl(),
                product.getIsAvailable(),
                product.getIsFavorite(),
                product.getTrackStock(),
                product.getStockQty(),
                recipe,
                modifiers
        );
    }

    /** bought-in: its cost price; made to order: the recipe total; null when unknown */
    static BigDecimal unitCost(Product product, List<RecipeItemResponse> recipe) {
        if (Boolean.TRUE.equals(product.getTrackStock())) {
            return product.getCostPrice();
        }
        if (recipe.isEmpty()) {
            return null;
        }
        return recipe.stream()
                .map(RecipeItemResponse::lineCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    private static RecipeItemResponse toRecipeItemResponse(RecipeItem item) {
        Ingredient ingredient = item.getIngredient();
        BigDecimal costPerUnit = ingredient.getCostPerUnit() == null ? BigDecimal.ZERO : ingredient.getCostPerUnit();
        return new RecipeItemResponse(
                ingredient.getId(),
                ingredient.getName(),
                ingredient.getUnit(),
                item.getQty(),
                costPerUnit,
                item.getQty().multiply(costPerUnit).setScale(COST_SCALE, RoundingMode.HALF_UP)
        );
    }
}
