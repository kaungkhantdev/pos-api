package com.astronity.pos.kitchen.repository;

import com.astronity.pos.kitchen.entity.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StationRepository extends JpaRepository<Station, Long> {
    @Query("SELECT s FROM Station s JOIN FETCH s.store WHERE s.store.id = :storeId ORDER BY s.name")
    List<Station> findAllByStoreId(@Param("storeId") Long storeId);
}
