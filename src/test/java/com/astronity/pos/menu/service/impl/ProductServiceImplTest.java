package com.astronity.pos.menu.service.impl;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.RecipeItem;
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
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceImplTest {
    @Mock private ProductRepository productRepository;
    @Mock private StoreRepository storeRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private StationRepository stationRepository;
    @Mock private IngredientRepository ingredientRepository;
    @Mock private ModifierRepository modifierRepository;
    @Mock private StockMovementRepository stockMovementRepository;
    @Mock private UserRepository userRepository;

    private ProductServiceImpl productService;

    private Store store;
    private Store otherStore;
    private Category category;
    private Station station;
    private Ingredient rice;
    private Ingredient chicken;
    private Modifier extraEgg;

    @BeforeEach
    public void setUp() {
        productService = new ProductServiceImpl(
                productRepository, storeRepository, categoryRepository, stationRepository,
                ingredientRepository, modifierRepository, stockMovementRepository, userRepository,
                new ProductMapper()
        );

        store = Store.builder().id(1L).name("Main Store").build();
        otherStore = Store.builder().id(2L).name("Other Store").build();
        category = Category.builder().id(1L).store(store).name("Mains").build();
        station = Station.builder().id(1L).store(store).name("Kitchen").build();
        rice = Ingredient.builder().id(10L).store(store).name("Rice").unit("g").costPerUnit(new BigDecimal("0.0200")).build();
        chicken = Ingredient.builder().id(11L).store(store).name("Chicken").unit("g").costPerUnit(new BigDecimal("0.1500")).build();
        extraEgg = Modifier.builder().id(20L).store(store).name("Extra egg").priceDelta(new BigDecimal("10.00")).isAvailable(true).build();
    }

    // ---------- create: made to order ----------

    @Test
    public void createProduct_madeToOrder_savesRecipeAndModifiers()
    {
        stubStoreCategoryStation();
        when(ingredientRepository.findAllById(any())).thenReturn(List.of(rice, chicken));
        when(modifierRepository.findAllById(any())).thenReturn(List.of(extraEgg));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        ProductRequest request = madeToOrder(
                List.of(new RecipeItemRequest(10L, new BigDecimal("200")), new RecipeItemRequest(11L, new BigDecimal("120"))),
                List.of(20L));
        ProductResponse result = productService.createProduct(request, "admin");

        Product saved = captureSaved();
        assertEquals("Chicken Rice Set", saved.getName());
        assertFalse(saved.getTrackStock());
        assertEquals(0, saved.getStockQty());
        assertNull(saved.getCostPrice(), "made-to-order cost comes from the recipe");
        assertEquals(2, saved.getRecipe().size());
        assertSame(saved, saved.getRecipe().getFirst().getProduct());
        assertEquals(List.of(extraEgg), List.copyOf(saved.getModifiers()));

        // 200 x 0.02 + 120 x 0.15 = 4 + 18
        assertEquals(new BigDecimal("22.0000"), result.unitCost());
        assertEquals(List.of("Chicken", "Rice"), result.recipe().stream().map(r -> r.ingredientName()).toList());
        assertEquals("Extra egg", result.modifiers().getFirst().name());
        verifyNoInteractions(stockMovementRepository);
    }

    @Test
    public void createProduct_defaultsAvailableAndNotFavourite()
    {
        stubStoreCategoryStation();
        when(ingredientRepository.findAllById(any())).thenReturn(List.of(rice));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        productService.createProduct(madeToOrder(List.of(new RecipeItemRequest(10L, BigDecimal.ONE)), List.of()), "admin");

        Product saved = captureSaved();
        assertTrue(saved.getIsAvailable());
        assertFalse(saved.getIsFavorite());
    }

    @Test
    public void createProduct_failRecipeRequiredWhenNotTracked()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        InvalidProductException ex = assertThrows(InvalidProductException.class,
                () -> productService.createProduct(madeToOrder(List.of(), List.of()), "admin"));
        assertEquals("PRODUCT_RECIPE_REQUIRED", ex.getCode());
        verify(productRepository, never()).save(any());
    }

    @Test
    public void createProduct_failDuplicateIngredientInRecipe()
    {
        stubStoreCategoryStation();
        ProductRequest request = madeToOrder(
                List.of(new RecipeItemRequest(10L, BigDecimal.ONE), new RecipeItemRequest(10L, BigDecimal.TEN)), List.of());

        InvalidProductException ex = assertThrows(InvalidProductException.class,
                () -> productService.createProduct(request, "admin"));
        assertEquals("PRODUCT_RECIPE_DUPLICATE_INGREDIENT", ex.getCode());
    }

    @Test
    public void createProduct_failIngredientFromAnotherStore()
    {
        stubStoreCategoryStation();
        Ingredient foreign = Ingredient.builder().id(10L).store(otherStore).name("Rice").build();
        when(ingredientRepository.findAllById(any())).thenReturn(List.of(foreign));

        assertThrows(IngredientNotFoundException.class, () -> productService.createProduct(
                madeToOrder(List.of(new RecipeItemRequest(10L, BigDecimal.ONE)), List.of()), "admin"));
    }

    @Test
    public void createProduct_failModifierNotFound()
    {
        stubStoreCategoryStation();
        when(ingredientRepository.findAllById(any())).thenReturn(List.of(rice));
        when(modifierRepository.findAllById(any())).thenReturn(List.of());

        assertThrows(ModifierNotFoundException.class, () -> productService.createProduct(
                madeToOrder(List.of(new RecipeItemRequest(10L, BigDecimal.ONE)), List.of(99L)), "admin"));
    }

    // ---------- create: bought in ----------

    @Test
    public void createProduct_boughtIn_writesOpeningStockMovement()
    {
        stubStoreCategoryStation();
        User admin = User.builder().id(5L).username("admin").build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        ProductResponse result = productService.createProduct(boughtIn(48, new BigDecimal("7.5000")), "admin");

        Product saved = captureSaved();
        assertTrue(saved.getTrackStock());
        assertEquals(48, saved.getStockQty());
        assertTrue(saved.getRecipe().isEmpty());
        assertEquals(new BigDecimal("7.5000"), result.unitCost());

        ArgumentCaptor<StockMovement> movement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movement.capture());
        assertSame(saved, movement.getValue().getProduct());
        assertEquals(MovementType.stock_in, movement.getValue().getType());
        assertEquals(BigDecimal.valueOf(48), movement.getValue().getQtyChange());
        assertEquals(BigDecimal.valueOf(48), movement.getValue().getBalanceAfter());
        assertEquals(new BigDecimal("7.5000"), movement.getValue().getUnitCost());
        assertEquals(ProductServiceImpl.OPENING_STOCK_REASON, movement.getValue().getReason());
        assertSame(admin, movement.getValue().getUser());
    }

    @Test
    public void createProduct_boughtIn_noMovementWithoutOpeningStock()
    {
        stubStoreCategoryStation();
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        productService.createProduct(boughtIn(null, null), "admin");

        assertEquals(0, captureSaved().getStockQty());
        verifyNoInteractions(stockMovementRepository);
    }

    @Test
    public void createProduct_failRecipeNotAllowedWhenTracked()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        ProductRequest request = request(true, 5, null, List.of(new RecipeItemRequest(10L, BigDecimal.ONE)), List.of(), null);

        InvalidProductException ex = assertThrows(InvalidProductException.class,
                () -> productService.createProduct(request, "admin"));
        assertEquals("PRODUCT_RECIPE_NOT_ALLOWED", ex.getCode());
    }

    // ---------- create: references ----------

    @Test
    public void createProduct_failNotFoundStore()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(StoreNotFoundException.class, () -> productService.createProduct(boughtIn(null, null), "admin"));
    }

    @Test
    public void createProduct_failCategoryFromAnotherStore()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(Category.builder().id(1L).store(otherStore).name("Theirs").build()));
        assertThrows(CategoryNotFoundException.class, () -> productService.createProduct(boughtIn(null, null), "admin"));
    }

    @Test
    public void createProduct_failNotFoundStation()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(StationNotFoundException.class, () -> productService.createProduct(boughtIn(null, null), "admin"));
    }

    @Test
    public void createProduct_failDuplicateSku()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(productRepository.existsByStoreIdAndSku(1L, "SKU-0087")).thenReturn(true);

        ProductRequest request = request(true, null, null, List.of(), List.of(), "  SKU-0087 ");
        assertThrows(DuplicateProductSkuException.class, () -> productService.createProduct(request, "admin"));
    }

    // ---------- update ----------

    @Test
    public void updateProduct_updatesRecipeInPlaceAndKeepsStock()
    {
        Product existing = existingMadeToOrder();
        RecipeItem riceRow = existing.getRecipe().getFirst();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));
        Ingredient egg = Ingredient.builder().id(12L).store(store).name("Egg").unit("pcs").costPerUnit(new BigDecimal("4.0000")).build();
        when(ingredientRepository.findAllById(any())).thenReturn(List.of(rice, egg));

        // rice changes amount, chicken is removed, egg is added
        ProductRequest request = madeToOrder(
                List.of(new RecipeItemRequest(10L, new BigDecimal("250")), new RecipeItemRequest(12L, BigDecimal.ONE)), List.of());
        ProductResponse result = productService.updateProduct(1L, request);

        assertEquals(2, existing.getRecipe().size());
        assertSame(riceRow, existing.getRecipe().getFirst(), "an ingredient that stays keeps its row");
        assertEquals(new BigDecimal("250"), riceRow.getQty());
        assertEquals(List.of(10L, 12L), existing.getRecipe().stream().map(r -> r.getIngredient().getId()).toList());
        assertEquals(7, existing.getStockQty(), "stock never changes from the edit form");
        assertEquals("Chicken Rice Set", existing.getName());
        // 250 x 0.02 + 1 x 4
        assertEquals(new BigDecimal("9.0000"), result.unitCost());
    }

    @Test
    public void updateProduct_switchingToTrackedDropsRecipe()
    {
        Product existing = existingMadeToOrder();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));

        productService.updateProduct(1L, boughtIn(99, new BigDecimal("5.0000")));

        assertTrue(existing.getTrackStock());
        assertTrue(existing.getRecipe().isEmpty());
        assertEquals(new BigDecimal("5.0000"), existing.getCostPrice());
        assertEquals(7, existing.getStockQty(), "openingStock is ignored on update");
        verifyNoInteractions(stockMovementRepository);
    }

    @Test
    public void updateProduct_failProductOfAnotherStore()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingMadeToOrder()));
        ProductRequest request = new ProductRequest(2L, 1L, 1L, null, null, "Chicken Rice Set", null,
                new BigDecimal("89.00"), null, null, true, false, true, null, List.of(), List.of());

        assertThrows(ProductNotFoundException.class, () -> productService.updateProduct(1L, request));
    }

    @Test
    public void updateProduct_failDuplicateSkuOfAnotherProduct()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingMadeToOrder()));
        when(productRepository.existsByStoreIdAndSkuAndIdNot(1L, "SKU-0087", 1L)).thenReturn(true);

        ProductRequest request = request(true, null, null, List.of(), List.of(), "SKU-0087");
        assertThrows(DuplicateProductSkuException.class, () -> productService.updateProduct(1L, request));
    }

    @Test
    public void updateProduct_failNotFoundProduct()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> productService.updateProduct(1L, boughtIn(null, null)));
    }

    // ---------- delete / get ----------

    @Test
    public void deleteProduct_successDelete()
    {
        Product existing = existingMadeToOrder();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        productService.deleteProduct(1L);
        verify(productRepository).delete(existing);
    }

    @Test
    public void deleteProduct_failWhenItHasStockHistory()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingMadeToOrder()));
        when(stockMovementRepository.existsByProductId(1L)).thenReturn(true);
        assertThrows(ProductInUseException.class, () -> productService.deleteProduct(1L));
        verify(productRepository, never()).delete(any());
    }

    @Test
    public void deleteProduct_failWhenOrdered()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.of(existingMadeToOrder()));
        when(productRepository.countOrderItems(1L)).thenReturn(3L);
        assertThrows(ProductInUseException.class, () -> productService.deleteProduct(1L));
        verify(productRepository, never()).delete(any());
    }

    @Test
    public void deleteProduct_failNotFoundProduct()
    {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> productService.deleteProduct(1L));
    }

    @Test
    public void getProductById_returnsRecipeAndCost()
    {
        when(productRepository.findDetailedById(1L)).thenReturn(Optional.of(existingMadeToOrder()));
        ProductResponse result = productService.getProductById(1L);
        assertEquals(2, result.recipe().size());
        // 200 x 0.02 + 120 x 0.15
        assertEquals(new BigDecimal("22.0000"), result.unitCost());
    }

    @Test
    public void getProductById_failNotFound()
    {
        when(productRepository.findDetailedById(1L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> productService.getProductById(1L));
    }

    // ---------- helpers ----------

    private void stubStoreCategoryStation() {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));
    }

    private Product captureSaved() {
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        return captor.getValue();
    }

    private Product existingMadeToOrder() {
        Product product = Product.builder()
                .id(1L).store(store).category(category).station(station)
                .name("Old name").price(new BigDecimal("80.00")).stockQty(7)
                .build();
        product.replaceRecipe(List.of(
                new RecipeLine(rice, new BigDecimal("200")),
                new RecipeLine(chicken, new BigDecimal("120"))));
        return product;
    }

    private ProductRequest madeToOrder(List<RecipeItemRequest> recipe, List<Long> modifierIds) {
        return request(false, null, null, recipe, modifierIds, null);
    }

    private ProductRequest boughtIn(Integer openingStock, BigDecimal costPrice) {
        return request(true, openingStock, costPrice, List.of(), List.of(), null);
    }

    private ProductRequest request(boolean trackStock, Integer openingStock, BigDecimal costPrice,
                                  List<RecipeItemRequest> recipe, List<Long> modifierIds, String sku) {
        return new ProductRequest(
                1L, 1L, 1L,
                sku, null,
                " Chicken Rice Set ", null,
                new BigDecimal("89.00"),
                costPrice,
                null,
                null, null,
                trackStock,
                openingStock,
                recipe,
                modifierIds
        );
    }
}
