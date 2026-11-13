package com.astronity.pos.table.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.table.dto.DiningTableRequest;
import com.astronity.pos.table.dto.DiningTableResponse;
import com.astronity.pos.table.service.DiningTableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/dining-table", version = "v1")
@RequiredArgsConstructor
public class DiningTableController {
    private final DiningTableService diningTableService;

    @PostMapping
    public ApiResponse<DiningTableResponse> createDiningTable(@Valid @RequestBody DiningTableRequest request)
    {
        return ApiResponse.ok(diningTableService.createDiningTable(request));
    }

    @PutMapping("{id}")
    public ApiResponse<DiningTableResponse> updateDiningTable(
            @PathVariable Long id,
            @Valid @RequestBody DiningTableRequest request
    )
    {
        return ApiResponse.ok(diningTableService.updateDiningTable(id, request));
    }

    @GetMapping("{id}")
    public ApiResponse<DiningTableResponse> getDiningTable(@PathVariable Long id)
    {
        return ApiResponse.ok(diningTableService.getDiningTableById(id));
    }

    @DeleteMapping("{id}")
    public ApiResponse<Void> deleteDiningTable(@PathVariable Long id)
    {
        diningTableService.deleteDiningTable(id);
        return ApiResponse.ok();
    }
}
