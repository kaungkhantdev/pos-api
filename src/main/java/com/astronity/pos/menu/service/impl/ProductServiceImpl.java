package com.astronity.pos.menu.service.impl;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.StockMovement;
import com.astronity.pos.inventory.enums.MovementType;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.inventory.repository.StockMovementRepository;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.exception.ModifierNotFoundException;
import com.astronity.pos.kitchen.exception.StationNotFoundException;
import com.astronity.pos.kitchen.repository.ModifierRepository;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.menu.dto.ProductRequest;
import com.astronity.pos.menu.dto.ProductResponse;
import com.astronity.pos.menu.dto.RecipeItemRequest;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.entity.Product.RecipeLine;
import com.astronity.pos.menu.exception.*;
import com.astronity.pos.menu.mapper.ProductMapper;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.menu.service.ProductService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    static final String OPENING_STOCK_REASON = "opening_stock";
    static final int LOW_STOCK_AT = 5;

    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final CategoryRepository categoryRepository;
    private final StationRepository stationRepository;
    private final IngredientRepository ingredientRepository;
    private final ModifierRepository modifierRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request, String username)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        checkRecipeRule(request);

        String sku = clean(request.sku());
        if (sku != null && productRepository.existsByStoreIdAndSku(store.getId(), sku)) {
            throw new DuplicateProductSkuException(sku);
        }

        boolean tracked = request.trackStock();
        int openingStock = tracked && request.openingStock() != null ? request.openingStock() : 0;
        Product product = Product.builder()
                .store(store)
                .category(findCategory(store, request.categoryId()))
                .station(findStation(store, request.stationId()))
                .sku(sku)
                .barcode(clean(request.barcode()))
                .name(request.name().trim())
                .description(clean(request.description()))
                .price(request.price())
                .costPrice(tracked ? request.costPrice() : null)
                .imageUrl(clean(request.imageUrl()))
                .isAvailable(request.isAvailable() == null || request.isAvailable())
                .isFavorite(Boolean.TRUE.equals(request.isFavorite()))
                .trackStock(tracked)
                .stockQty(openingStock)
                .build();
        product.replaceRecipe(recipeLines(store, request.recipe()));
        product.replaceModifiers(findModifiers(store, request.modifierIds()));
        Product saved = productRepository.save(product);

        // stock_qty only changes together with a movement row, same as ingredients
        if (openingStock > 0) {
            stockMovementRepository.save(StockMovement.builder()
                    .product(saved)
                    .type(MovementType.stock_in)
                    .qtyChange(BigDecimal.valueOf(openingStock))
                    .balanceAfter(BigDecimal.valueOf(openingStock))
                    .unitCost(saved.getCostPrice())
                    .reason(OPENING_STOCK_REASON)
                    .user(username == null ? null : userRepository.findByUsername(username).orElse(null))
                    .build());
        }
        return productMapper.toProductResponse(saved);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request)
    {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        // a product never moves between stores; another store's id means "not yours"
        Store store = product.getStore();
        if (!store.getId().equals(request.storeId())) {
            throw new ProductNotFoundException(id);
        }
        checkRecipeRule(request);

        String sku = clean(request.sku());
        if (sku != null && productRepository.existsByStoreIdAndSkuAndIdNot(store.getId(), sku, id)) {
            throw new DuplicateProductSkuException(sku);
        }

        boolean tracked = request.trackStock();
        product.setCategory(findCategory(store, request.categoryId()));
        product.setStation(findStation(store, request.stationId()));
        product.setSku(sku);
        product.setBarcode(clean(request.barcode()));
        product.setName(request.name().trim());
        product.setDescription(clean(request.description()));
        product.setPrice(request.price());
        product.setCostPrice(tracked ? request.costPrice() : null);
        product.setImageUrl(clean(request.imageUrl()));
        if (request.isAvailable() != null) {
            product.setIsAvailable(request.isAvailable());
        }
        if (request.isFavorite() != null) {
            product.setIsFavorite(request.isFavorite());
        }
        product.setTrackStock(tracked);
        // stock_qty and openingStock are left alone on purpose: use stock in / adjust to change stock
        product.replaceRecipe(recipeLines(store, request.recipe()));
        product.replaceModifiers(findModifiers(store, request.modifierIds()));

        return productMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id)
    {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        // both keep a foreign key to the product, so the delete would fail with a 500
        if (stockMovementRepository.existsByProductId(id)) {
            throw new ProductInUseException(id, "it has stock history");
        }
        if (productRepository.countOrderItems(id) > 0) {
            throw new ProductInUseException(id, "it has been ordered");
        }
        productRepository.delete(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id)
    {
        return productRepository.findDetailedById(id)
                .map(productMapper::toProductResponse)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getProducts(Long storeId, String search, Long categoryId, Long stationId,
                                             Boolean available, boolean lowStock, Pageable pageable) {
        return productRepository.findList(storeId, CategoryServiceImpl.toNamePattern(search), categoryId,
                        stationId, available, lowStock ? LOW_STOCK_AT : null, pageable)
                .map(productMapper::toProductResponse);
    }

    /** bought-in items track stock and have no recipe; made-to-order items need one */
    private static void checkRecipeRule(ProductRequest request) {
        boolean hasRecipe = !request.recipe().isEmpty();
        if (request.trackStock() && hasRecipe) {
            throw InvalidProductException.recipeNotAllowed();
        }
        if (!request.trackStock() && !hasRecipe) {
            throw InvalidProductException.recipeRequired();
        }
    }

    private Category findCategory(Store store, Long categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(c -> sameStore(store, c.getStore()))
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
    }

    private Station findStation(Store store, Long stationId) {
        return stationRepository.findById(stationId)
                .filter(s -> sameStore(store, s.getStore()))
                .orElseThrow(() -> new StationNotFoundException(stationId));
    }

    /** another store's ingredient is reported as not found, the same as one that doesn't exist */
    private List<RecipeLine> recipeLines(Store store, List<RecipeItemRequest> items) {
        Set<Long> seen = new HashSet<>();
        for (RecipeItemRequest item : items) {
            if (!seen.add(item.ingredientId())) {
                throw InvalidProductException.duplicateIngredient(item.ingredientId());
            }
        }
        Map<Long, Ingredient> found = ingredientRepository.findAllById(seen).stream()
                .filter(i -> sameStore(store, i.getStore()))
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));

        return items.stream()
                .map(item -> {
                    Ingredient ingredient = found.get(item.ingredientId());
                    if (ingredient == null) {
                        throw new IngredientNotFoundException(item.ingredientId());
                    }
                    return new RecipeLine(ingredient, item.qty());
                })
                .toList();
    }

    private List<Modifier> findModifiers(Store store, List<Long> modifierIds) {
        Set<Long> ids = new LinkedHashSet<>(modifierIds);
        Map<Long, Modifier> found = modifierRepository.findAllById(ids).stream()
                .filter(m -> sameStore(store, m.getStore()))
                .collect(Collectors.toMap(Modifier::getId, Function.identity()));

        return ids.stream()
                .map(id -> {
                    Modifier modifier = found.get(id);
                    if (modifier == null) {
                        throw new ModifierNotFoundException(id);
                    }
                    return modifier;
                })
                .toList();
    }

    private static boolean sameStore(Store store, Store other) {
        return other != null && store.getId().equals(other.getId());
    }

    /** trims; blank becomes null so "" doesn't collide with another blank SKU */
    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
