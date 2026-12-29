package com.astronity.pos.store.repository;

import com.astronity.pos.store.dto.PrinterResponse;
import com.astronity.pos.store.entity.Printer;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PrinterRepository extends CrudRepository<Printer, Long> {
    @Query("SELECT p FROM Printer p JOIN FETCH p.store WHERE p.store.id = :storeId ORDER BY p.name")
    List<Printer> findAllByStoreId(@Param("storeId") Long storeId);
}
