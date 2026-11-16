package com.astronity.pos.kitchen.repository;

import com.astronity.pos.kitchen.entity.Station;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StationRepository extends JpaRepository<Station, Long> {
}
