package com.astronity.pos.inventory.service;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.RecipeItem;
import com.astronity.pos.inventory.entity.StockMovement;
import com.astronity.pos.inventory.enums.MovementType;
import com.astronity.pos.inventory.repository.StockMovementRepository;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.entity.OrderItem;
import com.astronity.pos.order.entity.OrderItemModifier;
import com.astronity.pos.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Every stock change goes through here, so stock_qty and its stock_movements row always change together
 * (flowcharts 08 and 09). Stock may go below 0: an item can still be sold when the count is off.
 */
@Component
@RequiredArgsConstructor
public class StockLedger {
    public static final String SALE = "sale";

    private final StockMovementRepository stockMovementRepository;

    /** an order was paid: one sale movement per bought-in item, recipe ingredient and modifier ingredient */
    public void recordSale(Order order, User user) {
        for (OrderItem item : order.activeItems()) {
            Product product = item.getProduct();
            int qty = item.getQty();
            if (Boolean.TRUE.equals(product.getTrackStock())) {
                changeProduct(product, -qty, product.getCostPrice(), MovementType.sale, SALE, null, order, user);
            } else {
                for (RecipeItem r : product.getRecipe()) {
                    changeIngredient(r.getIngredient(), r.getQty().multiply(BigDecimal.valueOf(qty)).negate(),
                            r.getIngredient().getCostPerUnit(), MovementType.sale, SALE, null, order, user);
                }
            }
            for (OrderItemModifier m : item.getModifiers()) {
                Ingredient ingredient = m.getModifier().getIngredient();
                BigDecimal amount = m.getModifier().getIngredientQty();
                if (ingredient != null && amount != null) {
                    changeIngredient(ingredient, amount.multiply(BigDecimal.valueOf(qty)).negate(),
                            ingredient.getCostPerUnit(), MovementType.sale, SALE, null, order, user);
                }
            }
        }
    }

    /** bought-in products: stock is a whole number of pieces */
    public StockMovement changeProduct(Product product, int change, BigDecimal unitCost, MovementType type,
                                       String reason, String note, Order order, User user) {
        int balance = (product.getStockQty() == null ? 0 : product.getStockQty()) + change;
        product.setStockQty(balance);
        return stockMovementRepository.save(StockMovement.builder()
                .product(product)
                .type(type)
                .qtyChange(BigDecimal.valueOf(change))
                .unitCost(unitCost)
                .balanceAfter(BigDecimal.valueOf(balance))
                .reason(reason)
                .note(note)
                .order(order)
                .user(user)
                .build());
    }

    /** ingredients are counted in whole g / ml / pcs; a fractional use is rounded */
    public StockMovement changeIngredient(Ingredient ingredient, BigDecimal change, BigDecimal unitCost,
                                          MovementType type, String reason, String note, Order order, User user) {
        int whole = change.setScale(0, RoundingMode.HALF_UP).intValueExact();
        int balance = ingredient.getStockQty() + whole;
        ingredient.setStockQty(balance);
        return stockMovementRepository.save(StockMovement.builder()
                .ingredient(ingredient)
                .type(type)
                .qtyChange(BigDecimal.valueOf(whole))
                .unitCost(unitCost)
                .balanceAfter(BigDecimal.valueOf(balance))
                .reason(reason)
                .note(note)
                .order(order)
                .user(user)
                .build());
    }
}
