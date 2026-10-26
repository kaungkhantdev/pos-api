package com.astronity.pos.customer.repository;

import com.astronity.pos.customer.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    @Query("""
        SELECT c FROM Customer c
        WHERE c.store.id = :storeId
          AND (:search IS NULL OR :search = ''
               OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.phone) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%')))
    """)
    Page<Customer> searchCustomers(
            @Param("storeId") Long storeId,
            @Param("search") String search,
            Pageable pageable
    );

}
