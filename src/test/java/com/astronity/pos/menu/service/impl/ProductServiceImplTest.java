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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProductServiceImplTest {
    @Mock
    private ProductRepository productRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private StationRepository stationRepository;

    private ProductMapper productMapper;
    private ProductService productService;
    private Product product;
    private Category category;
    private Store store;
    private Station station;
    private ProductRequest productRequest;

    @BeforeEach
    public void setUp() {
        productMapper = new ProductMapper();
        productService = new ProductServiceImpl(
                productRepository,
                storeRepository,
                categoryRepository,
                stationRepository,
                productMapper
        );

        product = activeProduct();
        category = activeCategory();
        store = activeStore();
        station = activeStation();
        productRequest = productRequest();
    }

    @Test
    public void createProduct_successCreation()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));
        when(productRepository.save(any(Product.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse result = productService.createProduct(productRequest);
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());

        Product savedProduct = captor.getValue();

        assertEquals(productRequest.name(), savedProduct.getName());
        assertEquals(productRequest.price(), savedProduct.getPrice());
        assertEquals(productRequest.barcode(), savedProduct.getBarcode());

        assertSame(category, savedProduct.getCategory());
        assertSame(store, savedProduct.getStore());
        assertSame(station, savedProduct.getStation());
    }

    @Test
    public void createProduct_failNotFoundStore()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> productService.createProduct(productRequest)
        );
    }

    @Test
    public void createProduct_failNotFoundCategory()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                CategoryNotFoundException.class,
                () -> productService.createProduct(productRequest)
        );
    }

    @Test
    public void createProduct_failNotFoundStation()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                StationNotFoundException.class,
                () -> productService.createProduct(productRequest)
        );
    }

    @Test
    public void updateProduct_successUpdate()
    {
        Product existingProduct = activeProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingProduct));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));

        ProductResponse result = productService.updateProduct(1L, productRequest);

        assertEquals(productRequest.name(), existingProduct.getName());
        assertEquals(productRequest.price(), existingProduct.getPrice());
        assertEquals(productRequest.barcode(), existingProduct.getBarcode());
        assertSame(category, existingProduct.getCategory());
        assertSame(store, existingProduct.getStore());
        assertSame(station, existingProduct.getStation());
    }

    @Test
    public void updateProduct_failNotFoundProduct()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProduct(1L, productRequest)
        );
    }

    @Test
    public void updateProduct_failNotFoundStore()
    {
        Product existingProduct = activeProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingProduct));
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> productService.updateProduct(1L, productRequest)
        );
    }

    @Test
    public void updateProduct_failNotFoundCategory()
    {
        Product existingProduct = activeProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingProduct));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                CategoryNotFoundException.class,
                () -> productService.updateProduct(1L, productRequest)
        );
    }

    @Test
    public void updateProduct_failNotFoundStation()
    {
        Product existingProduct = activeProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingProduct));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StationNotFoundException.class,
                () -> productService.updateProduct(1L, productRequest)
        );
    }

    @Test
    public void deleteProduct_successDelete()
    {
        Product existingProduct = activeProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingProduct));
        productService.deleteProduct(1L);
        verify(productRepository).delete(existingProduct);
    }

    @Test
    public void deleteProduct_failNotFoundProduct()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProduct(1L, productRequest)
        );
    }

    private ProductRequest productRequest()
    {
        return new ProductRequest(
                1L,
                1L,
                1L,
                "345",
                "24oidjg",
                "Orange",
                "Description",
                BigDecimal.valueOf(100.00),
                "image.url",
                true,
                true,
                true,
                40
        );
    };
    private Product activeProduct()
    {
        return Product.builder().id(1L).name("Active Prouct").build();
    };

    private Store  activeStore()
    {
        return Store.builder().id(1L).name("Active Store").build();
    }

    private Category  activeCategory()
    {
        return Category.builder().id(1L).name("Active Category").build();
    }

    private Station activeStation()
    {
        return Station.builder().id(1L).name("Active Station").build();
    }
}
