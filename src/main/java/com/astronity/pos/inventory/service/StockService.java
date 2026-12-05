package com.astronity.pos.inventory.service;

import com.astronity.pos.inventory.dto.*;
import com.astronity.pos.inventory.enums.StockItemKind;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface StockService {
    List<BoughtInItemResponse> getBoughtIn(Long storeId);
    Page<StockMovementResponse> getMovements(Long storeId, StockItemKind kind, Pageable pageable);
    StockChangeResponse stockIn(StockInRequest request);
    StockChangeResponse adjust(AdjustStockRequest request);
}
