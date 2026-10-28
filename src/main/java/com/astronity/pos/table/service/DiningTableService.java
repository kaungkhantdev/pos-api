package com.astronity.pos.table.service;

import com.astronity.pos.table.dto.DiningTableRequest;
import com.astronity.pos.table.dto.DiningTableResponse;

public interface DiningTableService {
    DiningTableResponse createDiningTable(DiningTableRequest diningTableRequest);
    DiningTableResponse updateDiningTable(Long id, DiningTableRequest diningTableRequest);
    void deleteDiningTable(Long id);
    DiningTableResponse getDiningTableById(Long id);
}
