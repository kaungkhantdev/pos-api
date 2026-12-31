package com.astronity.pos.kitchen.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.kitchen.dto.KitchenTicketResponse;
import com.astronity.pos.kitchen.dto.TicketPriorityRequest;
import com.astronity.pos.kitchen.dto.TicketStatusRequest;
import com.astronity.pos.kitchen.service.KitchenTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/kitchen-ticket", version = "v1")
@RequiredArgsConstructor
public class KitchenTicketController {
    private final KitchenTicketService kitchenTicketService;

    /** the display board: open tickets plus the ones served in the last 2 hours; priority first, then oldest */
    @GetMapping
    @PreAuthorize("@permissions.has(#storeId, 'kitchen')")
    public ApiResponse<List<KitchenTicketResponse>> getBoard(
            @RequestParam Long storeId,
            @RequestParam(required = false) Long stationId
    )
    {
        return ApiResponse.ok(kitchenTicketService.getBoard(storeId, stationId));
    }

    /** move a ticket to another column; stamps started / ready / served times */
    @PostMapping("{id}/status")
    @PreAuthorize("@permissions.hasFor('ticket', #id, 'kitchen')")
    public ApiResponse<KitchenTicketResponse> moveTo(@PathVariable Long id, @Valid @RequestBody TicketStatusRequest request)
    {
        return ApiResponse.ok(kitchenTicketService.moveTo(id, request.status()));
    }

    @PostMapping("{id}/priority")
    @PreAuthorize("@permissions.hasFor('ticket', #id, 'kitchen')")
    public ApiResponse<KitchenTicketResponse> setPriority(@PathVariable Long id, @Valid @RequestBody TicketPriorityRequest request)
    {
        return ApiResponse.ok(kitchenTicketService.setPriority(id, request.isPriority()));
    }
}
