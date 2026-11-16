package com.astronity.pos.menu.service.impl;

import com.astronity.pos.menu.dto.ProductRequest;
import com.astronity.pos.menu.dto.ProductResponse;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.menu.exception.CategoryNotFoundException;
import com.astronity.pos.menu.exception.ProductNotFoundException;
import com.astronity.pos.kitchen.exception.StationNotFoundException;
import com.astronity.pos.menu.mapper.ProductMapper;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.menu.service.ProductService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final CategoryRepository categoryRepository;
    private final StationRepository stationRepository;
    private final ProductMapper productMapper;

    @Override
    public ProductResponse createProduct(ProductRequest request)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new CategoryNotFoundException(request.categoryId()));
        Station station = stationRepository.findById(request.stationId())
                .orElseThrow(() -> new StationNotFoundException(request.stationId()));

        Product product = Product.builder()
                .store(store)
                .category(category)
                .station(station)
                .name(request.name())
                .description(request.description())
                .sku(request.sku())
                .barcode(request.barcode())
                .price(request.price())
                .imageUrl(request.imageUrl())
                .isAvailable(request.isAvailable())
                .isFavorite(request.isFavorite())
                .trackStock(request.trackStock())
                .stockQty(request.stockQty())
                .build();
        return productMapper.toProductResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request)
    {
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new CategoryNotFoundException(request.categoryId()));
        Station station = stationRepository.findById(request.stationId())
                .orElseThrow(() -> new StationNotFoundException(request.stationId()));

        existingProduct.setName(request.name());
        existingProduct.setDescription(request.description());
        existingProduct.setSku(request.barcode());
        existingProduct.setBarcode(request.barcode());
        existingProduct.setPrice(request.price());
        existingProduct.setIsAvailable(request.isAvailable());
        existingProduct.setIsFavorite(request.isFavorite());
        existingProduct.setTrackStock(request.trackStock());
        existingProduct.setStockQty(request.stockQty());
        existingProduct.setStore(store);
        existingProduct.setCategory(category);
        existingProduct.setStation(station);

        return productMapper.toProductResponse(existingProduct);
    }

    @Override
    public void deleteProduct(Long id)
    {
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        productRepository.delete(existingProduct);
    }

    @Override
    public ProductResponse getProductById(Long id)
    {
        return productMapper.toProductResponse(
                productRepository.findById(id)
                        .orElseThrow(() -> new ProductNotFoundException(id))
        );
    }
}
