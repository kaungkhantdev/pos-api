package com.astronity.pos.order.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.order.dto.OrderRequest;
import com.astronity.pos.order.dto.OrderResponse;
import com.astronity.pos.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/order", version = "v1")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody OrderRequest orderRequest)
    {
        return ApiResponse.ok(orderService.createOrder(orderRequest));
    }

    @PutMapping("{id}")
    public ApiResponse<OrderResponse> updateOrder(@PathVariable Long id, @Valid @RequestBody OrderRequest orderRequest)
    {
        return ApiResponse.ok(orderService.updateOrder(id, orderRequest));
    }

    @GetMapping("{id}")
    public ApiResponse<OrderResponse> getOrder(@PathVariable Long id)
    {
        return ApiResponse.ok(orderService.getOrderById(id));
    }
}
