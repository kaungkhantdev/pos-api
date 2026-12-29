package com.astronity.pos.inventory.service.impl;

import com.astronity.pos.common.audit.AuditAction;
import com.astronity.pos.common.audit.AuditLogger;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.inventory.dto.*;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.entity.StockMovement;
import com.astronity.pos.inventory.enums.MovementType;
import com.astronity.pos.inventory.enums.StockItemKind;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.exception.InvalidStockChangeException;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.inventory.repository.StockMovementRepository;
import com.astronity.pos.inventory.service.StockLedger;
import com.astronity.pos.inventory.service.StockService;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.exception.ProductNotFoundException;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Stock In, Adjust and Movement History (flowcharts 08 and 09). */
@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {
    /** same as ProductServiceImpl.LOW_STOCK_AT: bought-in items are low at 5 pieces */
    static final int BOUGHT_IN_LOW_AT = 5;
    static final String STOCK_IN = "stock_in";

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final StockLedger stockLedger;
    private final CurrentUser currentUser;
    private final AuditLogger auditLogger;

    @Override
    @Transactional(readOnly = true)
    public List<BoughtInItemResponse> getBoughtIn(Long storeId) {
        return productRepository.findByStoreIdAndTrackStockTrueOrderByNameAsc(storeId).stream()
                .map(p -> new BoughtInItemResponse(
                        p.getId(),
                        p.getName(),
                        p.getSku(),
                        p.getCategory() == null ? null : p.getCategory().getName(),
                        p.getStockQty() == null ? 0 : p.getStockQty(),
                        BOUGHT_IN_LOW_AT,
                        p.getCostPrice()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StockMovementResponse> getMovements(Long storeId, StockItemKind kind, Pageable pageable) {
        return stockMovementRepository.findForStore(storeId, kind == null ? null : kind.name(), pageable)
                .map(StockServiceImpl::toResponse);
    }

    @Override
    @Transactional
    public StockChangeResponse stockIn(StockInRequest request) {
        int qty = wholeUnits(request.quantity());
        User user = currentUser.reference();
        BigDecimal unitCost = request.paid() == null ? null
                : request.paid().divide(BigDecimal.valueOf(qty), 4, RoundingMode.HALF_UP);
        String note = blankToNull(request.note());

        if (request.itemKind() == StockItemKind.ingredient) {
            Ingredient ingredient = ingredient(request.storeId(), request.itemId());
            if (unitCost != null) {
                ingredient.setCostPerUnit(averageCost(ingredient.getStockQty(), ingredient.getCostPerUnit(), qty, unitCost));
            }
            StockMovement m = stockLedger.changeIngredient(ingredient, BigDecimal.valueOf(qty), unitCost,
                    MovementType.stock_in, STOCK_IN, note, null, user);
            return new StockChangeResponse(toResponse(m), ingredient.getStockQty(), ingredient.getCostPerUnit());
        }
        Product product = boughtIn(request.storeId(), request.itemId());
        if (unitCost != null) {
            product.setCostPrice(averageCost(product.getStockQty() == null ? 0 : product.getStockQty(),
                    product.getCostPrice(), qty, unitCost));
        }
        StockMovement m = stockLedger.changeProduct(product, qty, unitCost, MovementType.stock_in, STOCK_IN, note, null, user);
        return new StockChangeResponse(toResponse(m), product.getStockQty(), product.getCostPrice());
    }

    @Override
    @Transactional
    public StockChangeResponse adjust(AdjustStockRequest request) {
        int counted = request.countedQty().setScale(0, RoundingMode.HALF_UP).intValueExact();
        User user = currentUser.reference();
        String reason = request.reason().name();
        String note = blankToNull(request.note());

        if (request.itemKind() == StockItemKind.ingredient) {
            Ingredient ingredient = ingredient(request.storeId(), request.itemId());
            int change = counted - ingredient.getStockQty();
            requireChange(change);
            int before = ingredient.getStockQty();
            StockMovement m = stockLedger.changeIngredient(ingredient, BigDecimal.valueOf(change),
                    ingredient.getCostPerUnit(), MovementType.adjustment, reason, note, null, user);
            auditAdjust("ingredient", ingredient.getId(), ingredient.getName(), before, counted, ingredient.getUnit(), reason);
            return new StockChangeResponse(toResponse(m), ingredient.getStockQty(), ingredient.getCostPerUnit());
        }
        Product product = boughtIn(request.storeId(), request.itemId());
        int change = counted - (product.getStockQty() == null ? 0 : product.getStockQty());
        requireChange(change);
        StockMovement m = stockLedger.changeProduct(product, change, product.getCostPrice(),
                MovementType.adjustment, reason, note, null, user);
        auditAdjust("product", product.getId(), product.getName(), counted - change, counted, "pcs", reason);
        return new StockChangeResponse(toResponse(m), product.getStockQty(), product.getCostPrice());
    }

    /**
     * The cost of one unit after a delivery: stock already on hand keeps its old cost, the delivery adds its own
     * (same sums as the Inventory screen shows while typing). 4 decimals, like ingredients.cost_per_unit.
     */
    static BigDecimal averageCost(int onHand, BigDecimal currentCost, int qty, BigDecimal unitCost) {
        int inStock = Math.max(0, onHand);
        BigDecimal now = currentCost == null ? BigDecimal.ZERO : currentCost;
        if (inStock == 0 || now.signum() == 0) {
            return unitCost.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal total = now.multiply(BigDecimal.valueOf(inStock)).add(unitCost.multiply(BigDecimal.valueOf(qty)));
        return total.divide(BigDecimal.valueOf(inStock + qty), 4, RoundingMode.HALF_UP);
    }

    private Ingredient ingredient(Long storeId, Long id) {
        Ingredient ingredient = ingredientRepository.findById(id).orElseThrow(() -> new IngredientNotFoundException(id));
        if (!ingredient.getStore().getId().equals(storeId)) {
            throw new IngredientNotFoundException(id);
        }
        return ingredient;
    }

    private Product boughtIn(Long storeId, Long id) {
        Product product = productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        if (!product.getStore().getId().equals(storeId)) {
            throw new ProductNotFoundException(id);
        }
        if (!Boolean.TRUE.equals(product.getTrackStock())) {
            throw new InvalidStockChangeException(product.getName() + " is made to order; change the stock of its ingredients");
        }
        return product;
    }

    /** stock is counted in whole g, ml or pieces */
    private static int wholeUnits(BigDecimal quantity) {
        int qty = quantity.setScale(0, RoundingMode.HALF_UP).intValueExact();
        if (qty <= 0) {
            throw new InvalidStockChangeException("Quantity must be at least 1");
        }
        return qty;
    }

    private void auditAdjust(String type, Long id, String name, int before, int after, String unit, String reason) {
        auditLogger.record(currentUser.id(), AuditAction.stock_adjust, type, id, name, true,
                "Stock " + before + " " + unit + " → " + after + " " + unit + ". Reason: " + reason.replace('_', ' ') + ".");
    }

    private static void requireChange(int change) {
        if (change == 0) {
            throw new InvalidStockChangeException("The count is the same as the stock on hand; nothing to adjust");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static StockMovementResponse toResponse(StockMovement m) {
        boolean ingredient = m.getIngredient() != null;
        return new StockMovementResponse(
                m.getId(),
                ingredient ? StockItemKind.ingredient : StockItemKind.product,
                ingredient ? m.getIngredient().getId() : m.getProduct().getId(),
                ingredient ? m.getIngredient().getName() : m.getProduct().getName(),
                m.getType(),
                m.getQtyChange(),
                m.getBalanceAfter(),
                m.getUnitCost(),
                m.getReason(),
                m.getNote(),
                m.getOrder() == null ? null : m.getOrder().getOrderNo(),
                m.getUser() == null ? null : m.getUser().getName(),
                m.getCreatedAt()
        );
    }
}
