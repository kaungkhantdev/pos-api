package com.astronity.pos.customer.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/customer", version = "v1")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;

    // GET /api/v1/customers?storeId=1&search=john&page=0&size=20
    @GetMapping
    public ApiResponse<List<CustomerResponse>> getCustomers(
            @RequestParam Long storeId,
            @RequestParam(required = false) String search,
            @ParameterObject @PageableDefault(size = 20, sort = "fullName") Pageable pageable
    )
    {
        return ApiResponse.ok(customerService.getCustomers(storeId, search, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getCustomer(@PathVariable Long id)
    {
        return ApiResponse.ok(customerService.getCustomerById(id));
    }

    @PostMapping
    public ApiResponse<CustomerResponse> createCustomer(@Valid @RequestBody CustomerRequest request)
    {
        return ApiResponse.ok(customerService.createCustomer(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CustomerResponse> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request
    )
    {
        return ApiResponse.ok(customerService.updateCustomer(id, request));
    }
}
