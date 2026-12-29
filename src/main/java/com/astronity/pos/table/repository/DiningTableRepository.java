package com.astronity.pos.table.repository;

import com.astronity.pos.table.entity.DiningTable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {
    @EntityGraph(attributePaths = {"store", "reservedCustomer"})
    List<DiningTable> findByStoreIdOrderByNameAsc(Long storeId);

    @Query("""
        SELECT CASE WHEN count(t) > 0 THEN true ELSE false END FROM DiningTable t
        WHERE t.store.id = :storeId AND lower(t.name) = lower(:name)
          AND (:excludeId IS NULL OR t.id <> :excludeId)
        """)
    boolean existsName(@Param("storeId") Long storeId, @Param("name") String name, @Param("excludeId") Long excludeId);
}
