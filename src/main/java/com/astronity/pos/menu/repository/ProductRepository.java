package com.astronity.pos.menu.repository;

import com.astronity.pos.menu.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    /** one product with what its response shows */
    @EntityGraph(attributePaths = {"store", "category", "station"})
    Optional<Product> findDetailedById(Long id);

    boolean existsByStoreIdAndSku(Long storeId, String sku);

    boolean existsByStoreIdAndSkuAndIdNot(Long storeId, String sku, Long id);

    /** order_items has no entity yet, so this is native; order lines keep a foreign key to the product */
    @Query(value = "SELECT COUNT(*) FROM order_items WHERE product_id = :id", nativeQuery = true)
    long countOrderItems(@Param("id") Long id);
}
