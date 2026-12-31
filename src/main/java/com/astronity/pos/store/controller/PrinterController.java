package com.astronity.pos.store.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.store.dto.PrinterRequest;
import com.astronity.pos.store.dto.PrinterResponse;
import com.astronity.pos.store.service.PrinterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/printer", version = "v1")
@RequiredArgsConstructor
public class PrinterController {
    private final PrinterService printerService;

    // GET /api/v1/printer?storeId=1
    @GetMapping
    @PreAuthorize("@permissions.memberOf(#storeId)")
    public ApiResponse<List<PrinterResponse>> getPrinters(@RequestParam Long storeId) {
        return ApiResponse.ok(printerService.getAllPrintersByStoreId(storeId));
    }

    @PostMapping
    @PreAuthorize("@permissions.has(#printerRequest.storeId(), 'settings')")
    public ApiResponse<PrinterResponse> createPrinter(@Valid @RequestBody PrinterRequest printerRequest)
    {
        return ApiResponse.ok(printerService.createPrinter(printerRequest));
    }

    @PutMapping("{id}")
    @PreAuthorize("@permissions.all(@permissions.hasFor('printer', #id, 'settings'), @permissions.has(#printerRequest.storeId(), 'settings'))")
    public ApiResponse<PrinterResponse> updatePrinter(
            @PathVariable Long id,
            @Valid @RequestBody PrinterRequest printerRequest
    )
    {
        return ApiResponse.ok(printerService.updatePrinter(id, printerRequest));
    }

    @GetMapping("{id}")
    @PreAuthorize("@permissions.memberFor('printer', #id)")
    public ApiResponse<PrinterResponse> getPrinter(@PathVariable Long id)
    {
        return ApiResponse.ok(printerService.getPrinterById(id));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("@permissions.hasFor('printer', #id, 'settings')")
    public ApiResponse<Void> deletePrinter(@PathVariable Long id)
    {
        printerService.deletePrinter(id);
        return ApiResponse.ok();
    }
}
