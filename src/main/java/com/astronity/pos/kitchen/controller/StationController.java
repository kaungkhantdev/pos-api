package com.astronity.pos.kitchen.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.kitchen.dto.StationOptionResponse;
import com.astronity.pos.kitchen.dto.StationRequest;
import com.astronity.pos.kitchen.dto.StationResponse;
import com.astronity.pos.kitchen.service.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/station", version = "v1")
@RequiredArgsConstructor
public class StationController {
    private final StationService stationService;

    @GetMapping
    public ApiResponse<List<StationResponse>> getStations(@RequestParam Long storeId) {
        return ApiResponse.ok(stationService.getAllStationsByStoreId(storeId));
    }

    @PostMapping
    public ApiResponse<StationResponse> createStation(@Valid @RequestBody StationRequest request)
    {
        return ApiResponse.ok(stationService.createStation(request));
    }

    @PutMapping("{id}")
    public ApiResponse<StationResponse> updateStation(
            @PathVariable Long id,
            @Valid @RequestBody StationRequest request
    )
    {
        return ApiResponse.ok(stationService.updateStation(id, request));
    }

    @GetMapping("{id}")
    public ApiResponse<StationResponse> getStation(@PathVariable Long id)
    {
        return ApiResponse.ok(stationService.getStationById(id));
    }

    @DeleteMapping("{id}")
    public ApiResponse<Void> deleteStation(@PathVariable Long id)
    {
        stationService.deleteStation(id);
        return ApiResponse.ok();
    }

    @GetMapping("/options")
    public ApiResponse<List<StationOptionResponse>> getStationOptions(@RequestParam("storeId") Long storeId)
    {
        return ApiResponse.ok(stationService.getStationOptionsByStoreId(storeId));
    }
}
