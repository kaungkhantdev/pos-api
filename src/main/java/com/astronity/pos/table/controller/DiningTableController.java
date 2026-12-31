package com.astronity.pos.table.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.table.dto.*;
import com.astronity.pos.table.service.DiningTableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/dining-table", version = "v1")
@RequiredArgsConstructor
public class DiningTableController {
    private final DiningTableService diningTableService;

    /** the whole floor plan of a store, with the unpaid order at each table */
    @GetMapping
    @PreAuthorize("@permissions.has(#storeId, 'pos', 'settings')")
    public ApiResponse<List<DiningTableResponse>> getFloor(@RequestParam Long storeId)
    {
        return ApiResponse.ok(diningTableService.getFloor(storeId));
    }

    @GetMapping("{id}")
    @PreAuthorize("@permissions.hasFor('table', #id, 'pos', 'settings')")
    public ApiResponse<DiningTableResponse> getDiningTable(@PathVariable Long id)
    {
        return ApiResponse.ok(diningTableService.getDiningTableById(id));
    }

    @PostMapping
    @PreAuthorize("@permissions.has(#request.storeId(), 'settings')")
    public ApiResponse<DiningTableResponse> createDiningTable(@Valid @RequestBody DiningTableRequest request)
    {
        return ApiResponse.ok(diningTableService.createDiningTable(request));
    }

    @PutMapping("{id}")
    @PreAuthorize("@permissions.hasFor('table', #id, 'settings')")
    public ApiResponse<DiningTableResponse> updateDiningTable(
            @PathVariable Long id,
            @Valid @RequestBody DiningTableRequest request
    )
    {
        return ApiResponse.ok(diningTableService.updateDiningTable(id, request));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("@permissions.hasFor('table', #id, 'settings')")
    public ApiResponse<Void> deleteDiningTable(@PathVariable Long id)
    {
        diningTableService.deleteDiningTable(id);
        return ApiResponse.ok();
    }

    @PostMapping("{id}/reserve")
    @PreAuthorize("@permissions.hasFor('table', #id, 'pos')")
    public ApiResponse<DiningTableResponse> reserve(@PathVariable Long id, @Valid @RequestBody ReserveTableRequest request)
    {
        return ApiResponse.ok(diningTableService.reserve(id, request));
    }

    /** clears a reservation; refused while the table has an unpaid order */
    @PostMapping("{id}/free")
    @PreAuthorize("@permissions.hasFor('table', #id, 'pos')")
    public ApiResponse<DiningTableResponse> free(@PathVariable Long id)
    {
        return ApiResponse.ok(diningTableService.free(id));
    }

    /** returns the two tables after the move */
    @PostMapping("{id}/transfer")
    @PreAuthorize("@permissions.hasFor('table', #id, 'pos')")
    public ApiResponse<List<DiningTableResponse>> transfer(
            @PathVariable Long id,
            @Valid @RequestBody TransferTableRequest request
    )
    {
        return ApiResponse.ok(diningTableService.transfer(id, request));
    }

    /** returns every table of the merged order */
    @PostMapping("merge")
    @PreAuthorize("@permissions.has(#storeId, 'pos')")
    public ApiResponse<List<DiningTableResponse>> merge(
            @RequestParam Long storeId,
            @Valid @RequestBody MergeTablesRequest request
    )
    {
        return ApiResponse.ok(diningTableService.merge(storeId, request));
    }
}
