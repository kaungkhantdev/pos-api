package com.astronity.pos.menu.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.menu.dto.ProductRequest;
import com.astronity.pos.menu.dto.ProductResponse;
import com.astronity.pos.menu.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/product", version = "v1")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @PostMapping
    public ApiResponse<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal Jwt jwt
    )
    {
        return ApiResponse.ok(productService.createProduct(request, jwt == null ? null : jwt.getSubject()));
    }

    @GetMapping("{id}")
    public ApiResponse<ProductResponse> getProduct(@PathVariable Long id)
    {
        return ApiResponse.ok(productService.getProductById(id));
    }

    @PutMapping("{id}")
    public ApiResponse<ProductResponse> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request)
    {
        return ApiResponse.ok(productService.updateProduct(id, request));
    }

    @DeleteMapping("{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id)
    {
        productService.deleteProduct(id);
        return ApiResponse.ok();
    }
}
