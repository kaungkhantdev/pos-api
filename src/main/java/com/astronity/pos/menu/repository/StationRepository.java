package com.astronity.pos.menu.repository;

import com.astronity.pos.menu.entity.Station;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StationRepository extends JpaRepository<Station, Long> {
}
