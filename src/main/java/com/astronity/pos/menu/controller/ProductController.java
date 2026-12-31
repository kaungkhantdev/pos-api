package com.astronity.pos.menu.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.menu.dto.ProductRequest;
import com.astronity.pos.menu.dto.ProductResponse;
import com.astronity.pos.menu.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/product", version = "v1")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @GetMapping
    @PreAuthorize("@permissions.memberOf(#storeId)")
    public ApiResponse<List<ProductResponse>> getProducts(
            @RequestParam Long storeId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long stationId,
            @RequestParam(required = false) Boolean available,
            @RequestParam(defaultValue = "false") boolean lowStock,
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable
    )
    {
        return ApiResponse.ok(productService.getProducts(storeId, search, categoryId, stationId, available, lowStock, pageable));
    }

    @PostMapping
    @PreAuthorize("@permissions.has(#request.storeId(), 'menu')")
    public ApiResponse<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal Jwt jwt
    )
    {
        return ApiResponse.ok(productService.createProduct(request, jwt == null ? null : jwt.getSubject()));
    }

    @GetMapping("{id}")
    @PreAuthorize("@permissions.memberFor('product', #id)")
    public ApiResponse<ProductResponse> getProduct(@PathVariable Long id)
    {
        return ApiResponse.ok(productService.getProductById(id));
    }

    @PutMapping("{id}")
    @PreAuthorize("@permissions.hasFor('product', #id, 'menu')")
    public ApiResponse<ProductResponse> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request)
    {
        return ApiResponse.ok(productService.updateProduct(id, request));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("@permissions.hasFor('product', #id, 'menu')")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id)
    {
        productService.deleteProduct(id);
        return ApiResponse.ok();
    }
}
