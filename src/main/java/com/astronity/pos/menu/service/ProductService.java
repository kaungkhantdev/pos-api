package com.astronity.pos.menu.service;

import com.astronity.pos.menu.dto.ProductRequest;
import com.astronity.pos.menu.dto.ProductResponse;

public interface ProductService {
    ProductResponse createProduct(ProductRequest request);
    ProductResponse updateProduct(Long id, ProductRequest request);
    void deleteProduct(Long id);
    ProductResponse getProductById(Long id);
}
