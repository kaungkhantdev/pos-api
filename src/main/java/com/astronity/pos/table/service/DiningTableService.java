package com.astronity.pos.table.service;

import com.astronity.pos.table.dto.*;

import java.util.List;

public interface DiningTableService {
    /** the whole floor of a store, with who is seated where */
    List<DiningTableResponse> getFloor(Long storeId);
    DiningTableResponse getDiningTableById(Long id);
    DiningTableResponse createDiningTable(DiningTableRequest request);
    DiningTableResponse updateDiningTable(Long id, DiningTableRequest request);
    void deleteDiningTable(Long id);

    DiningTableResponse reserve(Long id, ReserveTableRequest request);
    /** clears a reservation or a stuck status; refused while the table has an unpaid order */
    DiningTableResponse free(Long id);
    /** moves the party (its order) to another, available table */
    List<DiningTableResponse> transfer(Long id, TransferTableRequest request);
    /** joins tables onto one bill: the first table's order keeps everyone's items */
    List<DiningTableResponse> merge(Long storeId, MergeTablesRequest request);
}
