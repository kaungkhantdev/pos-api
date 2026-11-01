package com.astronity.pos.menu.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.menu.dto.StationRequest;
import com.astronity.pos.menu.dto.StationResponse;
import com.astronity.pos.menu.entity.Station;
import com.astronity.pos.menu.service.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/station", version = "v1")
@RequiredArgsConstructor
public class StationController {
    private final StationService stationService;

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
}
