package com.astronity.pos.kitchen.service.impl;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.kitchen.dto.ModifierRequest;
import com.astronity.pos.kitchen.dto.ModifierResponse;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.exception.ModifierNotFoundException;
import com.astronity.pos.kitchen.mapper.ModifierMapper;
import com.astronity.pos.kitchen.repository.ModifierRepository;
import com.astronity.pos.kitchen.service.ModifierService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.astronity.pos.kitchen.exception.ModifierInUseException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ModifierServiceImplTest {
    @Mock
    private ModifierRepository modifierRepository;
    @Mock
    private IngredientRepository ingredientRepository;
    @Mock
    private StoreRepository storeRepository;

    private ModifierService modifierService;
    private ModifierMapper modifierMapper;
    private ModifierRequest modifierRequest;
    private Store store;
    private Ingredient ingredient;

    @BeforeEach
    public void setUp() {
        modifierMapper = new ModifierMapper();
        modifierService = new ModifierServiceImpl(
                modifierRepository,
                ingredientRepository,
                storeRepository,
                modifierMapper
        );

        store = activeStore();
        ingredient = activeIngredient();
        modifierRequest = activeModifierRequest();
    }

    @Test
    public void createModifier_failNotFoundIngredient()
    {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                IngredientNotFoundException.class,
                () -> modifierService.createModifier(modifierRequest)
        );
    }

    @Test
    public void createModifier_failNotFoundStore()
    {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(ingredient));
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> modifierService.createModifier(modifierRequest)
        );
    }

    @Test
    public void createModifier_success()
    {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(ingredient));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(modifierRepository.save(any(Modifier.class)))
                .thenAnswer(invocation ->  invocation.getArgument(0));
        ModifierResponse result = modifierService.createModifier(modifierRequest);

        ArgumentCaptor<Modifier> captor = ArgumentCaptor.forClass(Modifier.class);
        verify(modifierRepository).save(captor.capture());
        Modifier savedModifier = captor.getValue();

        assertEquals(savedModifier.getName(), modifierRequest.name());
        assertEquals(savedModifier.getPriceDelta(), modifierRequest.priceDelta());
        assertEquals(savedModifier.getIngredientQty(), modifierRequest.ingredientQty());
        assertEquals(savedModifier.getIsAvailable(), modifierRequest.isAvailable());

        assertSame(savedModifier.getIngredient(), ingredient);
        assertSame(savedModifier.getStore(), store);
    }

    @Test
    public void updateModifier_failNotFoundModifier()
    {
        when(modifierRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                ModifierNotFoundException.class,
                () -> modifierService.updateModifier(1L, modifierRequest)
        );
    }

    @Test
    public void updateModifier_success()
    {
        Modifier existingModifier = activeModifier();
        when(modifierRepository.findById(1L)).thenReturn(Optional.of(existingModifier));
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(ingredient));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));

        ModifierResponse result = modifierService.updateModifier(1L, modifierRequest);

        assertEquals(existingModifier.getName(), modifierRequest.name());
        assertEquals(existingModifier.getPriceDelta(), modifierRequest.priceDelta());

        assertEquals(existingModifier.getIngredientQty(), modifierRequest.ingredientQty());
        assertSame(existingModifier.getIngredient(), ingredient);
        assertSame(existingModifier.getStore(), store);
    }

    @Test
    public void createModifier_withoutIngredient()
    {
        // e.g. "Extra spicy": no stock is deducted, so no ingredient or amount
        var request = new ModifierRequest(1L, null, "  Extra spicy ", BigDecimal.ZERO, BigDecimal.valueOf(5), null);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(modifierRepository.save(any(Modifier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ModifierResponse result = modifierService.createModifier(request);

        verify(ingredientRepository, never()).findById(any());
        assertNull(result.ingredientId());
        assertNull(result.ingredientName());
        assertNull(result.ingredientQty()); // dropped: it means nothing without an ingredient
        assertEquals("Extra spicy", result.name());
        assertFalse(result.isAvailable()); // missing → not available, never NULL
    }

    @Test
    public void updateModifier_canRemoveTheIngredient()
    {
        Modifier existing = Modifier.builder().id(1L).store(store).ingredient(ingredient)
                .name("Add egg").priceDelta(BigDecimal.TEN).ingredientQty(BigDecimal.ONE).isAvailable(true).build();
        when(modifierRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));

        modifierService.updateModifier(1L,
                new ModifierRequest(1L, null, "Add egg", BigDecimal.TEN, BigDecimal.ONE, true));

        assertNull(existing.getIngredient());
        assertNull(existing.getIngredientQty());
    }

    @Test
    public void getModifiersByStoreId_listsModifiersWithoutIngredient()
    {
        Modifier spicy = Modifier.builder().id(4L).store(Store.builder().id(1L).name("Main").build())
                .name("Extra spicy").priceDelta(BigDecimal.ZERO).isAvailable(true).build();
        when(storeRepository.existsById(1L)).thenReturn(true);
        when(modifierRepository.findByStoreIdOrderByName(1L)).thenReturn(List.of(spicy));

        ModifierResponse result = modifierService.getModifiersByStoreId(1L).getFirst();

        assertNull(result.ingredientId());
        assertNull(result.ingredientName());
    }

    private ModifierRequest activeModifierRequest() {
        return new ModifierRequest(
                1L,
                1L,
                "Testing",
                BigDecimal.valueOf(30),
                BigDecimal.valueOf(3),
                true
        );
    }

    private Modifier activeModifier() {
        return Modifier.builder()
                .id(1L)
                .name("Testing")
                .build();
    }

    @Test
    public void deleteModifier_failWhenOrdered()
    {
        when(modifierRepository.findById(1L)).thenReturn(Optional.of(activeModifier()));
        when(modifierRepository.countOrderItemModifiers(1L)).thenReturn(2L);
        assertThrows(ModifierInUseException.class, () -> modifierService.deleteModifier(1L));
        verify(modifierRepository, never()).delete(any());
    }

    @Test
    public void getModifiersByStoreId_returnsTheStoresModifiers()
    {
        Modifier modifier = Modifier.builder().id(3L).store(Store.builder().id(1L).name("Main").build())
                .ingredient(Ingredient.builder().id(1L).name("Egg").build())
                .name("Extra egg").priceDelta(BigDecimal.TEN).ingredientQty(BigDecimal.ONE).isAvailable(true).build();
        when(storeRepository.existsById(1L)).thenReturn(true);
        when(modifierRepository.findByStoreIdOrderByName(1L)).thenReturn(List.of(modifier));

        List<ModifierResponse> result = modifierService.getModifiersByStoreId(1L);

        assertEquals(1, result.size());
        assertEquals("Extra egg", result.getFirst().name());
    }

    @Test
    public void getModifiersByStoreId_failNotFoundStore()
    {
        when(storeRepository.existsById(1L)).thenReturn(false);
        assertThrows(StoreNotFoundException.class, () -> modifierService.getModifiersByStoreId(1L));
    }

    private Store activeStore()
    {
        return Store.builder().id(1L).build();
    }

    private Ingredient activeIngredient()
    {
        return Ingredient.builder().id(1L).store(Store.builder().id(1L).build()).build();
    }
}
