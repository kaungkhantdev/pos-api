package com.astronity.pos.customer.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.customer.dto.CustomerOrderResponse;
import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.service.CustomerService;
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
@RequestMapping(path = "/api/{version}/customer", version = "v1")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;

    /** GET /api/v1/customer?storeId=1&search=anong&page=0&size=20 (search matches name, email or phone digits) */
    @GetMapping
    @PreAuthorize("@permissions.has(#storeId, 'pos')")
    public ApiResponse<List<CustomerResponse>> getCustomers(
            @RequestParam Long storeId,
            @RequestParam(required = false) String search,
            @ParameterObject @PageableDefault(size = 20, sort = "fullName") Pageable pageable
    )
    {
        return ApiResponse.ok(customerService.getCustomers(storeId, search, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permissions.hasFor('customer', #id, 'pos')")
    public ApiResponse<CustomerResponse> getCustomer(@PathVariable Long id)
    {
        return ApiResponse.ok(customerService.getCustomerById(id));
    }

    /** Purchase History: paid orders, newest first */
    @GetMapping("/{id}/orders")
    @PreAuthorize("@permissions.hasFor('customer', #id, 'pos')")
    public ApiResponse<List<CustomerOrderResponse>> getCustomerOrders(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 20, sort = "closedAt", direction = Sort.Direction.DESC) Pageable pageable
    )
    {
        return ApiResponse.ok(customerService.getCustomerOrders(id, pageable));
    }

    @PostMapping
    @PreAuthorize("@permissions.has(#request.storeId(), 'pos')")
    public ApiResponse<CustomerResponse> createCustomer(@Valid @RequestBody CustomerRequest request)
    {
        return ApiResponse.ok(customerService.createCustomer(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permissions.hasFor('customer', #id, 'pos')")
    public ApiResponse<CustomerResponse> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request
    )
    {
        return ApiResponse.ok(customerService.updateCustomer(id, request));
    }

    /** past orders are kept as walk-ins */
    @DeleteMapping("/{id}")
    @PreAuthorize("@permissions.hasFor('customer', #id, 'pos')")
    public ApiResponse<Void> deleteCustomer(@PathVariable Long id)
    {
        customerService.deleteCustomer(id);
        return ApiResponse.ok();
    }
}
