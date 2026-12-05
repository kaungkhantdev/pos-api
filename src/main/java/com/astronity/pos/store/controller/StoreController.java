package com.astronity.pos.store.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.store.dto.StoreRequest;
import com.astronity.pos.store.dto.StoreResponse;
import com.astronity.pos.store.service.StoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/store", version = "v1")
@RequiredArgsConstructor
public class StoreController {
    private final StoreService storeService;

    @PostMapping
    public ApiResponse<StoreResponse> createStore(@Valid @RequestBody StoreRequest storeRequest)
    {
        return ApiResponse.ok(storeService.createStore(storeRequest));
    }

    @PutMapping("{id}")
    public ApiResponse<StoreResponse> updateStore(
            @PathVariable Long id,
            @Valid @RequestBody StoreRequest storeRequest
    )
    {
        return ApiResponse.ok(storeService.updateStore(id, storeRequest));
    }

    @GetMapping("{id}")
    public ApiResponse<StoreResponse> getStore(@PathVariable Long id)
    {
        return ApiResponse.ok(storeService.getStoreById(id));
    }
}
