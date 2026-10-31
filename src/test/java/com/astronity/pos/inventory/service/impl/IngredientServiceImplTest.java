package com.astronity.pos.inventory.service.impl;

import com.astronity.pos.inventory.dto.IngredientRequest;
import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.mapper.IngredientMapper;
import com.astronity.pos.inventory.repository.IngredientRepository;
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
public class IngredientServiceImplTest {
    @Mock
    private IngredientRepository ingredientRepository;
    @Mock
    private StoreRepository storeRepository;

    private IngredientServiceImpl ingredientService;
    private IngredientMapper ingredientMapper;
    private IngredientRequest request;
    private Ingredient ingredient;
    private Store store;

    @BeforeEach
    public void setUp() {
        ingredientMapper = new IngredientMapper();

        ingredientService = new IngredientServiceImpl(ingredientRepository, storeRepository, ingredientMapper);
        request = activeIngredientRequest();
        ingredient = activateIngredient();
        store = activeStore();
    }

    @Test
    public void createIngredient_saveSuccess()
    {
        // Arrange
        when(storeRepository.findById(1L))
            .thenReturn(Optional.of(store));
        when(ingredientRepository.save(any(Ingredient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        IngredientResponse result = ingredientService.createIngredient(request);

        // Assert
        ArgumentCaptor<Ingredient> argument = ArgumentCaptor.forClass(Ingredient.class);
        verify(ingredientRepository).save(argument.capture());
        Ingredient savedIngredient = argument.getValue();

        assertEquals(request.name(), savedIngredient.getName());
        assertEquals(request.sku(), savedIngredient.getSku());
        assertSame(store, savedIngredient.getStore());
    }

    @Test
    public void createIngredient_failNotFoundStore()
    {
        when(storeRepository.findById(1L))
            .thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> ingredientService.createIngredient(request)
        );
    }

    @Test
    public void updateIngredient_saveSuccess()
    {
        Ingredient existingIngredient = activateIngredient();
        when(ingredientRepository.findById(1L))
            .thenReturn(Optional.of(existingIngredient));
        when(storeRepository.findById(1L))
            .thenReturn(Optional.of(store));

        IngredientResponse result = ingredientService.updateIngredient(1L, request);

        assertEquals(request.name(), existingIngredient.getName());
        assertEquals(request.sku(), existingIngredient.getSku());
        assertSame(store, existingIngredient.getStore());
    }

    @Test
    public void updateIngredient_failNotFoundIngredient()
    {
        when(ingredientRepository.findById(1L))
            .thenReturn(Optional.empty());
        assertThrows(
                IngredientNotFoundException.class,
                () -> ingredientService.updateIngredient(1L, request)
        );
    }

    @Test
    public void updateIngredient_failNotFoundStore()
    {
        when(ingredientRepository.findById(1L))
                .thenReturn(Optional.of(ingredient));
        when(storeRepository.findById(1L))
                .thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> ingredientService.updateIngredient(1L, request)
        );
    }

    @Test
    public void deleteIngredient_saveSuccess()
    {
        when(ingredientRepository.findById(1L))
            .thenReturn(Optional.of(ingredient));
        ingredientService.deleteIngredient(1L);

        verify(ingredientRepository).delete(ingredient);
    }

    @Test
    public void deleteIngredient_failNotFoundIngredient()
    {
        when(ingredientRepository.findById(1L))
            .thenReturn(Optional.empty());
        assertThrows(
                IngredientNotFoundException.class,
                () -> ingredientService.deleteIngredient(1L)
        );
    }

    private Ingredient activateIngredient()
    {
        return Ingredient.builder()
                .name("Testing")
                .sku("Testing")
                .unit("Testing")
                .build();
    }

    private IngredientRequest activeIngredientRequest()
    {
        return new IngredientRequest(
                1L,
                "Testing",
                "Testing",
                "5",
                BigDecimal.valueOf(3),
                BigDecimal.valueOf(40),
                2

        );
    }

    private Store activeStore()
    {
        return Store.builder()
                .name("Testing")
                .build();
    }

}
