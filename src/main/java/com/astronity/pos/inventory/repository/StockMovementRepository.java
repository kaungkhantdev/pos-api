package com.astronity.pos.inventory.repository;

import com.astronity.pos.inventory.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    boolean existsByIngredientId(Long ingredientId);

    boolean existsByProductId(Long productId);
}
