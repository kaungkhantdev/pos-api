package com.astronity.pos.menu.repository;

import com.astronity.pos.menu.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = {"store", "category", "station"})
    @Query(value = """
    SELECT p FROM Product p
        WHERE p.store.id = :storeId
          AND (:pattern IS NULL
               OR lower(p.name) LIKE :pattern ESCAPE '\\'
               OR lower(p.sku) LIKE :pattern ESCAPE '\\'
               OR p.barcode LIKE :pattern ESCAPE '\\')
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:stationId IS NULL OR p.station.id = :stationId)
          AND (:available IS NULL OR p.isAvailable = :available)
          AND (:lowStockAt IS NULL OR (p.trackStock = true AND p.stockQty <= :lowStockAt))
    """,
    countQuery = """
     SELECT count(p) FROM Product p
        WHERE p.store.id = :storeId
          AND (:pattern IS NULL
               OR lower(p.name) LIKE :pattern ESCAPE '\\'
               OR lower(p.sku) LIKE :pattern ESCAPE '\\'
               OR p.barcode LIKE :pattern ESCAPE '\\')
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:stationId IS NULL OR p.station.id = :stationId)
          AND (:available IS NULL OR p.isAvailable = :available)
          AND (:lowStockAt IS NULL OR (p.trackStock = true AND p.stockQty <= :lowStockAt))
     """)
    Page<Product> findList(
            @Param("storeId") Long storeId,
            @Param("pattern") String pattern,
            @Param("categoryId") Long categoryId,
            @Param("stationId") Long stationId,
            @Param("available") Boolean available,
            @Param("lowStockAt") Integer lowStockAt,
            Pageable pageable
    );

    /** one product with what its response shows */
    @EntityGraph(attributePaths = {"store", "category", "station"})
    Optional<Product> findDetailedById(Long id);

    /** bought-in products, for the Inventory screen */
    @EntityGraph(attributePaths = "category")
    List<Product> findByStoreIdAndTrackStockTrueOrderByNameAsc(Long storeId);

    boolean existsByStoreIdAndSku(Long storeId, String sku);

    boolean existsByStoreIdAndSkuAndIdNot(Long storeId, String sku, Long id);

    /** order_items has no entity yet, so this is native; order lines keep a foreign key to the product */
    @Query(value = "SELECT COUNT(*) FROM order_items WHERE product_id = :id", nativeQuery = true)
    long countOrderItems(@Param("id") Long id);
}
