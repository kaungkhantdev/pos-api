package com.astronity.pos.menu.repository;

import com.astronity.pos.menu.dto.CategoryListResponse;
import com.astronity.pos.menu.dto.CategoryOptionResponse;
import com.astronity.pos.menu.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    @Query(
            value = """
                SELECT c.id, s.id, s.name, c.name, c.description, c.sortOrder, c.isActive,
                       cast(count(p.id) as Integer), c.createdAt, c.updatedAt
                FROM Category c JOIN c.store s
                LEFT JOIN Product p ON p.category = c
                WHERE s.id = :storeId
                  AND (:namePattern IS NULL OR lower(c.name) LIKE :namePattern ESCAPE '\\')
                  AND (:active IS NULL OR c.isActive = :active)
                GROUP BY c.id, s.id, s.name
            """,
            countQuery = """
                SELECT count(c) FROM Category c
                WHERE c.store.id = :storeId
                  AND (:namePattern IS NULL OR lower(c.name) LIKE :namePattern ESCAPE '\\')
                  AND (:active IS NULL OR c.isActive = :active)
            """
    )
    /**
     * @param namePattern lower-case LIKE pattern (e.g. "%sushi%"), or null for every name
     * @param active      true / false to filter by status, or null for both
     */
    Page<CategoryListResponse> findListByStoreId(
            @Param("storeId") Long storeId,
            @Param("namePattern") String namePattern,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Query("""
        SELECT c.id, c.name FROM Category c
            WHERE c.store.id = :storeId AND c.isActive = true
                ORDER BY c.name
    """)
    List<CategoryOptionResponse> findOptionsByStoreId(@Param("storeId") Long storeId);
}
