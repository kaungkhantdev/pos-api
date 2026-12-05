package com.astronity.pos.inventory.repository;

import com.astronity.pos.inventory.dto.IngredientOptionResponse;
import com.astronity.pos.inventory.entity.Ingredient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {
    @EntityGraph(attributePaths = "store")
    Page<Ingredient> findByStoreId(Long storeId, Pageable pageable);

    boolean existsByStoreIdAndSku(Long storeId, String sku);

    boolean existsByStoreIdAndSkuAndIdNot(Long storeId, String sku, Long id);

    @Query("SELECT COUNT(r) > 0 FROM RecipeItem r WHERE r.ingredient.id = :id")
    boolean isUsedInRecipe(@Param("id") Long id);

    @Query("SELECT COUNT(m) > 0 FROM Modifier m WHERE m.ingredient.id = :id")
    boolean isUsedByModifier(@Param("id") Long id);

    @Query("SELECT i.id, i.name FROM Ingredient i WHERE i.store.id = :storeId ORDER BY i.name")
    List<IngredientOptionResponse> findOptionsByStoreId(@Param("storeId") Long storeId);
}
