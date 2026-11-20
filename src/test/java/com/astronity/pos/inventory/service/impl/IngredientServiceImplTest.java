package com.astronity.pos.inventory.service.impl;

import com.astronity.pos.inventory.dto.CreateIngredientRequest;
import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.dto.UpdateIngredientRequest;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.StockMovement;
import com.astronity.pos.inventory.enums.MovementType;
import com.astronity.pos.inventory.exception.DuplicateIngredientSkuException;
import com.astronity.pos.inventory.exception.IngredientInUseException;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.mapper.IngredientMapper;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.inventory.repository.StockMovementRepository;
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
public class IngredientServiceImplTest {
    @Mock
    private IngredientRepository ingredientRepository;
    @Mock
    private StockMovementRepository stockMovementRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private UserRepository userRepository;

    private IngredientServiceImpl ingredientService;
    private Store store;
    private Ingredient ingredient;

    @BeforeEach
    public void setUp() {
        ingredientService = new IngredientServiceImpl(
                ingredientRepository, stockMovementRepository, storeRepository, userRepository, new IngredientMapper());
        store = Store.builder().id(1L).name("Testing").build();
        ingredient = Ingredient.builder()
                .id(5L)
                .store(store)
                .name("Milk")
                .sku("ING-001")
                .unit("ml")
                .reorderLevel(BigDecimal.valueOf(1000))
                .costPerUnit(BigDecimal.ONE)
                .stockQty(400)
                .build();
    }

    // ---------- create ----------

    @Test
    public void createIngredient_saveSuccess_recordsOpeningStockMovement()
    {
        User user = User.builder().id(9L).username("somchai").build();
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findByUsername("somchai")).thenReturn(Optional.of(user));

        IngredientResponse result = ingredientService.createIngredient(createRequest(500), "somchai");

        ArgumentCaptor<Ingredient> saved = ArgumentCaptor.forClass(Ingredient.class);
        verify(ingredientRepository).save(saved.capture());
        assertEquals("Milk", saved.getValue().getName());
        assertSame(store, saved.getValue().getStore());
        assertEquals(500, result.stockQty());

        ArgumentCaptor<StockMovement> movement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movement.capture());
        assertEquals(MovementType.stock_in, movement.getValue().getType());
        assertEquals(0, BigDecimal.valueOf(500).compareTo(movement.getValue().getQtyChange()));
        assertEquals(0, BigDecimal.valueOf(500).compareTo(movement.getValue().getBalanceAfter()));
        assertEquals(IngredientServiceImpl.OPENING_STOCK_REASON, movement.getValue().getReason());
        assertSame(saved.getValue(), movement.getValue().getIngredient());
        assertSame(user, movement.getValue().getUser());
    }

    @Test
    public void createIngredient_noOpeningStock_noMovement()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(inv -> inv.getArgument(0));

        IngredientResponse result = ingredientService.createIngredient(createRequest(null), "somchai");

        assertEquals(0, result.stockQty());
        verifyNoInteractions(stockMovementRepository);
    }

    @Test
    public void createIngredient_failNotFoundStore()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(StoreNotFoundException.class,
                () -> ingredientService.createIngredient(createRequest(0), "somchai"));
    }

    @Test
    public void createIngredient_failDuplicateSku()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(ingredientRepository.existsByStoreIdAndSku(1L, "ING-001")).thenReturn(true);

        assertThrows(DuplicateIngredientSkuException.class,
                () -> ingredientService.createIngredient(createRequest(0), "somchai"));
        verify(ingredientRepository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    public void updateIngredient_saveSuccess_keepsStock()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.of(ingredient));

        IngredientResponse result = ingredientService.updateIngredient(5L, updateRequest("ING-002"));

        assertEquals(5L, result.id());
        assertEquals("Oat Milk", ingredient.getName());
        assertEquals("ING-002", ingredient.getSku());
        assertEquals(400, ingredient.getStockQty());
        verify(ingredientRepository, never()).save(any());
        verifyNoInteractions(stockMovementRepository);
    }

    @Test
    public void updateIngredient_failNotFoundIngredient()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(IngredientNotFoundException.class,
                () -> ingredientService.updateIngredient(5L, updateRequest("ING-002")));
    }

    @Test
    public void updateIngredient_failDuplicateSku()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.of(ingredient));
        when(ingredientRepository.existsByStoreIdAndSkuAndIdNot(1L, "ING-002", 5L)).thenReturn(true);

        assertThrows(DuplicateIngredientSkuException.class,
                () -> ingredientService.updateIngredient(5L, updateRequest("ING-002")));
        assertEquals("Milk", ingredient.getName());
    }

    // ---------- delete ----------

    @Test
    public void deleteIngredient_saveSuccess()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.of(ingredient));

        ingredientService.deleteIngredient(5L);

        verify(ingredientRepository).delete(ingredient);
    }

    @Test
    public void deleteIngredient_failNotFoundIngredient()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(IngredientNotFoundException.class, () -> ingredientService.deleteIngredient(5L));
    }

    @Test
    public void deleteIngredient_failUsedInRecipe()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.of(ingredient));
        when(ingredientRepository.isUsedInRecipe(5L)).thenReturn(true);

        assertThrows(IngredientInUseException.class, () -> ingredientService.deleteIngredient(5L));
        verify(ingredientRepository, never()).delete(any());
    }

    @Test
    public void deleteIngredient_failUsedByModifier()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.of(ingredient));
        when(ingredientRepository.isUsedByModifier(5L)).thenReturn(true);

        assertThrows(IngredientInUseException.class, () -> ingredientService.deleteIngredient(5L));
        verify(ingredientRepository, never()).delete(any());
    }

    @Test
    public void deleteIngredient_failHasStockHistory()
    {
        when(ingredientRepository.findById(5L)).thenReturn(Optional.of(ingredient));
        when(stockMovementRepository.existsByIngredientId(5L)).thenReturn(true);

        assertThrows(IngredientInUseException.class, () -> ingredientService.deleteIngredient(5L));
        verify(ingredientRepository, never()).delete(any());
    }
    

    private CreateIngredientRequest createRequest(Integer openingStock)
    {
        return new CreateIngredientRequest(
                1L, "Milk", "ING-001", "ml",
                BigDecimal.valueOf(1000), BigDecimal.ONE, openingStock);
    }

    private UpdateIngredientRequest updateRequest(String sku)
    {
        return new UpdateIngredientRequest(
                "Oat Milk", sku, "ml", BigDecimal.valueOf(800), BigDecimal.valueOf(2));
    }
}
