package com.astronity.pos.inventory.service.impl;

import com.astronity.pos.inventory.dto.CreateIngredientRequest;
import com.astronity.pos.inventory.dto.IngredientOptionResponse;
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
import com.astronity.pos.inventory.service.IngredientService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class IngredientServiceImpl implements IngredientService {
    static final String OPENING_STOCK_REASON = "opening_stock";

    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository stockMovementRepository;
    private final StoreRepository storeRepository;
    private final UserRepository userRepository;
    private final IngredientMapper ingredientMapper;

    @Override
    @Transactional
    public IngredientResponse createIngredient(CreateIngredientRequest request, String username)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        if (ingredientRepository.existsByStoreIdAndSku(store.getId(), request.sku())) {
            throw new DuplicateIngredientSkuException(request.sku());
        }

        int openingStock = request.openingStock() == null ? 0 : request.openingStock();
        Ingredient ingredient = Ingredient.builder()
                .store(store)
                .name(request.name().trim())
                .sku(request.sku().trim())
                .unit(request.unit())
                .reorderLevel(request.reorderLevel())
                .costPerUnit(request.costPerUnit())
                .stockQty(openingStock)
                .build();
        Ingredient savedIngredient = ingredientRepository.save(ingredient);

        // stock_qty only changes together with a movement row (see erd.md, Recipes and stock movements)
        if (openingStock > 0) {
            stockMovementRepository.save(StockMovement.builder()
                    .ingredient(savedIngredient)
                    .type(MovementType.stock_in)
                    .qtyChange(BigDecimal.valueOf(openingStock))
                    .balanceAfter(BigDecimal.valueOf(openingStock))
                    .reason(OPENING_STOCK_REASON)
                    .user(userRepository.findByUsername(username).orElse(null))
                    .build());
        }
        return ingredientMapper.toIngredientResponse(savedIngredient);
    }

    @Override
    @Transactional
    public IngredientResponse updateIngredient(Long id, UpdateIngredientRequest request)
    {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IngredientNotFoundException(id));
        if (ingredientRepository.existsByStoreIdAndSkuAndIdNot(ingredient.getStore().getId(), request.sku(), id)) {
            throw new DuplicateIngredientSkuException(request.sku());
        }

        // stock_qty is left alone on purpose: use Stock In / Adjust to change it
        ingredient.setName(request.name().trim());
        ingredient.setSku(request.sku().trim());
        ingredient.setUnit(request.unit());
        ingredient.setReorderLevel(request.reorderLevel());
        ingredient.setCostPerUnit(request.costPerUnit());

        return ingredientMapper.toIngredientResponse(ingredient);
    }

    @Override
    @Transactional
    public void deleteIngredient(Long id) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IngredientNotFoundException(id));

        // recipe_items would cascade silently, and the other two would fail on their foreign key
        if (ingredientRepository.isUsedInRecipe(id)) {
            throw new IngredientInUseException(id, "it is used in a product recipe");
        }
        if (ingredientRepository.isUsedByModifier(id)) {
            throw new IngredientInUseException(id, "it is used by a modifier");
        }
        if (stockMovementRepository.existsByIngredientId(id)) {
            throw new IngredientInUseException(id, "it has stock history");
        }
        ingredientRepository.delete(ingredient);
    }

    @Override
    public IngredientResponse getIngredientById(Long id)
    {
        return ingredientMapper.toIngredientResponse(
                ingredientRepository.findById(id)
                        .orElseThrow(() -> new IngredientNotFoundException(id))
        );
    }

    @Override
    public Page<IngredientResponse> getIngredientsByStoreId(Long storeId, Pageable pageable) {
        return ingredientRepository.findByStoreId(storeId, pageable)
                .map(ingredientMapper::toIngredientResponse);
    }

    @Override
    public List<IngredientOptionResponse> getIngredientOptionsByStoreId(Long storeId) {
        return ingredientRepository.findOptionsByStoreId(storeId);
    }
}
