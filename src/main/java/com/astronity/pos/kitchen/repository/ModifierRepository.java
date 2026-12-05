package com.astronity.pos.kitchen.repository;

import com.astronity.pos.kitchen.entity.Modifier;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ModifierRepository extends JpaRepository<Modifier, Long> {
    @EntityGraph(attributePaths = {"store", "ingredient"})
    List<Modifier> findByStoreIdOrderByName(Long storeId);

    /** order_item_modifiers has no entity yet, so this is native; it keeps a foreign key to the modifier */
    @Query(value = "SELECT COUNT(*) FROM order_item_modifiers WHERE modifier_id = :id", nativeQuery = true)
    long countOrderItemModifiers(@Param("id") Long id);
}
