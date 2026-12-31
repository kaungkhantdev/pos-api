package com.astronity.pos.inventory.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.inventory.dto.*;
import com.astronity.pos.inventory.enums.StockItemKind;
import com.astronity.pos.inventory.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Inventory screen: bought-in items, Stock In, Adjust and Movement History. */
@RestController
@RequestMapping(path = "/api/{version}/stock", version = "v1")
@RequiredArgsConstructor
public class StockController {
    private final StockService stockService;

    @GetMapping("bought-in")
    @PreAuthorize("@permissions.has(#storeId, 'inventory')")
    public ApiResponse<List<BoughtInItemResponse>> getBoughtIn(@RequestParam Long storeId)
    {
        return ApiResponse.ok(stockService.getBoughtIn(storeId));
    }

    /** newest first; kind = ingredient | product, or both when left out */
    @GetMapping("movements")
    @PreAuthorize("@permissions.has(#storeId, 'inventory')")
    public ApiResponse<List<StockMovementResponse>> getMovements(
            @RequestParam Long storeId,
            @RequestParam(required = false) StockItemKind kind,
            @ParameterObject @PageableDefault(size = 50, sort = {"createdAt", "id"}, direction = Sort.Direction.DESC) Pageable pageable
    )
    {
        return ApiResponse.ok(stockService.getMovements(storeId, kind, pageable));
    }

    @PostMapping("stock-in")
    @PreAuthorize("@permissions.has(#request.storeId(), 'inventory')")
    public ApiResponse<StockChangeResponse> stockIn(@Valid @RequestBody StockInRequest request)
    {
        return ApiResponse.ok(stockService.stockIn(request));
    }

    @PostMapping("adjust")
    @PreAuthorize("@permissions.has(#request.storeId(), 'inventory')")
    public ApiResponse<StockChangeResponse> adjust(@Valid @RequestBody AdjustStockRequest request)
    {
        return ApiResponse.ok(stockService.adjust(request));
    }
}
