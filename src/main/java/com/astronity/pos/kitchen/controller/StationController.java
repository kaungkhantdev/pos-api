package com.astronity.pos.kitchen.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.kitchen.dto.StationOptionResponse;
import com.astronity.pos.kitchen.dto.StationRequest;
import com.astronity.pos.kitchen.dto.StationResponse;
import com.astronity.pos.kitchen.service.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/station", version = "v1")
@RequiredArgsConstructor
public class StationController {
    private final StationService stationService;

    @GetMapping
    @PreAuthorize("@permissions.memberOf(#storeId)")
    public ApiResponse<List<StationResponse>> getStations(@RequestParam Long storeId) {
        return ApiResponse.ok(stationService.getAllStationsByStoreId(storeId));
    }

    @PostMapping
    @PreAuthorize("@permissions.has(#request.storeId(), 'settings')")
    public ApiResponse<StationResponse> createStation(@Valid @RequestBody StationRequest request)
    {
        return ApiResponse.ok(stationService.createStation(request));
    }

    @PutMapping("{id}")
    @PreAuthorize("@permissions.all(@permissions.hasFor('station', #id, 'settings'), @permissions.has(#request.storeId(), 'settings'))")
    public ApiResponse<StationResponse> updateStation(
            @PathVariable Long id,
            @Valid @RequestBody StationRequest request
    )
    {
        return ApiResponse.ok(stationService.updateStation(id, request));
    }

    @GetMapping("{id}")
    @PreAuthorize("@permissions.memberFor('station', #id)")
    public ApiResponse<StationResponse> getStation(@PathVariable Long id)
    {
        return ApiResponse.ok(stationService.getStationById(id));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("@permissions.hasFor('station', #id, 'settings')")
    public ApiResponse<Void> deleteStation(@PathVariable Long id)
    {
        stationService.deleteStation(id);
        return ApiResponse.ok();
    }

    @GetMapping("/options")
    @PreAuthorize("@permissions.memberOf(#storeId)")
    public ApiResponse<List<StationOptionResponse>> getStationOptions(@RequestParam("storeId") Long storeId)
    {
        return ApiResponse.ok(stationService.getStationOptionsByStoreId(storeId));
    }
}
