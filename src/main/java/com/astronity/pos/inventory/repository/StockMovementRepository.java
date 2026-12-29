package com.astronity.pos.inventory.repository;

import com.astronity.pos.inventory.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    boolean existsByIngredientId(Long ingredientId);
    boolean existsByProductId(Long productId);

    /** Movement History of a store; kind: "ingredient", "product" or null for both */
    @EntityGraph(attributePaths = {"ingredient", "product", "order", "user"})
    @Query(value = """
        SELECT m FROM StockMovement m
        LEFT JOIN m.ingredient i LEFT JOIN m.product p
        WHERE (i.store.id = :storeId OR p.store.id = :storeId)
          AND (:kind IS NULL
               OR (:kind = 'ingredient' AND m.ingredient IS NOT NULL)
               OR (:kind = 'product' AND m.product IS NOT NULL))
        """,
        countQuery = """
        SELECT count(m) FROM StockMovement m
        LEFT JOIN m.ingredient i LEFT JOIN m.product p
        WHERE (i.store.id = :storeId OR p.store.id = :storeId)
          AND (:kind IS NULL
               OR (:kind = 'ingredient' AND m.ingredient IS NOT NULL)
               OR (:kind = 'product' AND m.product IS NOT NULL))
        """)
    Page<StockMovement> findForStore(@Param("storeId") Long storeId, @Param("kind") String kind, Pageable pageable);
}
