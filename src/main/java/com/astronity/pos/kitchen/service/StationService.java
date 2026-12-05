package com.astronity.pos.kitchen.service;

import com.astronity.pos.kitchen.dto.StationOptionResponse;
import com.astronity.pos.kitchen.dto.StationRequest;
import com.astronity.pos.kitchen.dto.StationResponse;

import java.util.List;

public interface StationService {
    StationResponse createStation(StationRequest request);
    StationResponse updateStation(Long id, StationRequest request);
    void deleteStation(Long id);
    StationResponse getStationById(Long id);
    List<StationResponse> getAllStationsByStoreId(Long storeId);
    List<StationOptionResponse> getStationOptionsByStoreId(Long storeId);
}
