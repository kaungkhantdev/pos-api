package com.astronity.pos.menu.mapper;

import com.astronity.pos.menu.dto.StationResponse;
import com.astronity.pos.menu.entity.Station;
import org.springframework.stereotype.Component;

@Component
public class StationMapper {
    public StationResponse toStationResponse(Station station) {
        return new StationResponse(
                station.getId(),
                station.getStore().getId(),
                station.getStore().getName(),
                station.getName(),
                station.getType(),
                station.getPrinter().getId(),
                station.getPrinter().getName()
        );
    }
}
