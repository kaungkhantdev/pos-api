package com.astronity.pos.menu.service;

import com.astronity.pos.menu.dto.ProductRequest;
import com.astronity.pos.menu.dto.ProductResponse;

public interface ProductService {
    /** @param username who adds it; recorded on the opening stock movement */
    ProductResponse createProduct(ProductRequest request, String username);
    ProductResponse updateProduct(Long id, ProductRequest request);
    void deleteProduct(Long id);
    ProductResponse getProductById(Long id);
}
