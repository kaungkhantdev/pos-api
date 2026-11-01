package com.astronity.pos.menu.service;

import com.astronity.pos.menu.dto.StationRequest;
import com.astronity.pos.menu.dto.StationResponse;

public interface StationService {
    StationResponse createStation(StationRequest request);
    StationResponse updateStation(Long id, StationRequest request);
    void deleteStation(Long id);
    StationResponse getStationById(Long id);
}
