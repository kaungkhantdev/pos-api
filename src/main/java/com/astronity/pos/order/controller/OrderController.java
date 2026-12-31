package com.astronity.pos.order.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.order.dto.*;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/order", version = "v1")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    /** GET /api/v1/order?storeId=1&type=dine_in&tab=open&search=T5 (tab: open | completed) */
    @GetMapping
    @PreAuthorize("@permissions.has(#storeId, 'pos', 'void')")
    public ApiResponse<List<OrderSummaryResponse>> getOrders(
            @RequestParam Long storeId,
            @RequestParam(required = false) OrderType type,
            @RequestParam(required = false) String tab,
            @RequestParam(required = false) String search,
            @ParameterObject @PageableDefault(size = 20, sort = "openedAt", direction = Sort.Direction.DESC) Pageable pageable
    )
    {
        return ApiResponse.ok(orderService.getOrders(storeId, type, tab, search, pageable));
    }

    @GetMapping("{id}")
    @PreAuthorize("@permissions.hasFor('order', #id, 'pos', 'void')")
    public ApiResponse<OrderResponse> getOrder(@PathVariable Long id)
    {
        return ApiResponse.ok(orderService.getOrderById(id));
    }

    /** a new order from the POS cart; ?send=true also sends it to the kitchen (dine-in) */
    @PostMapping
    @PreAuthorize("@orderAccess.canCreate(#request)")
    public ApiResponse<OrderResponse> createOrder(
            @Valid @RequestBody OrderRequest request,
            @RequestParam(defaultValue = "false") boolean send
    )
    {
        return ApiResponse.ok(orderService.createOrder(request, send));
    }

    /** updates an open order; items replace the lines not sent yet */
    @PutMapping("{id}")
    @PreAuthorize("@orderAccess.canUpdate(#id, #request)")
    public ApiResponse<OrderResponse> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody OrderRequest request,
            @RequestParam(defaultValue = "false") boolean send
    )
    {
        return ApiResponse.ok(orderService.updateOrder(id, request, send));
    }

    @PostMapping("{id}/send")
    @PreAuthorize("@permissions.hasFor('order', #id, 'pos')")
    public ApiResponse<OrderResponse> send(@PathVariable Long id)
    {
        return ApiResponse.ok(orderService.sendToKitchen(id));
    }

    @PostMapping("{id}/hold")
    @PreAuthorize("@permissions.hasFor('order', #id, 'pos')")
    public ApiResponse<OrderResponse> hold(@PathVariable Long id)
    {
        return ApiResponse.ok(orderService.hold(id));
    }

    @PostMapping("{id}/resume")
    @PreAuthorize("@permissions.hasFor('order', #id, 'pos')")
    public ApiResponse<OrderResponse> resume(@PathVariable Long id)
    {
        return ApiResponse.ok(orderService.resume(id));
    }

    @PostMapping("{id}/bill")
    @PreAuthorize("@permissions.hasFor('order', #id, 'pos')")
    public ApiResponse<OrderResponse> requestBill(@PathVariable Long id)
    {
        return ApiResponse.ok(orderService.requestBill(id));
    }

    /** one payment; pay again until nothing is due (split payment) */
    @PostMapping("{id}/payments")
    @PreAuthorize("@permissions.hasFor('order', #id, 'pos')")
    public ApiResponse<OrderResponse> pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest request)
    {
        return ApiResponse.ok(orderService.pay(id, request));
    }

    @PostMapping("{id}/refunds")
    @PreAuthorize("@permissions.hasFor('order', #id, 'void')")
    public ApiResponse<OrderResponse> refund(@PathVariable Long id, @Valid @RequestBody RefundRequest request)
    {
        return ApiResponse.ok(orderService.refund(id, request));
    }

    /** an unsent item is removed; a sent one stays, crossed out */
    @PostMapping("{id}/items/{itemId}/void")
    @PreAuthorize("@permissions.hasFor('order', #id, 'void')")
    public ApiResponse<OrderResponse> voidItem(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @Valid @RequestBody VoidRequest request
    )
    {
        return ApiResponse.ok(orderService.voidItem(id, itemId, request));
    }

    /** cancels an unpaid order */
    @PostMapping("{id}/void")
    @PreAuthorize("@permissions.hasFor('order', #id, 'void')")
    public ApiResponse<OrderResponse> voidOrder(@PathVariable Long id, @Valid @RequestBody VoidRequest request)
    {
        return ApiResponse.ok(orderService.voidOrder(id, request));
    }
}
