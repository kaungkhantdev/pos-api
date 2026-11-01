package com.astronity.pos.menu.mapper;

import com.astronity.pos.menu.dto.ProductResponse;
import com.astronity.pos.menu.entity.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {
    public ProductResponse toProductResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getStore().getId(),
                product.getStore().getName(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getStation().getId(),
                product.getStation().getName(),
                product.getSku(),
                product.getBarcode(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getImageUrl(),
                product.getIsAvailable(),
                product.getIsFavorite(),
                product.getTrackStock(),
                product.getStockQty()
        );
    }
}
