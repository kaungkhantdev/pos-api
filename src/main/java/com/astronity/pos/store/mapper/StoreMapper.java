package com.astronity.pos.store.mapper;

import com.astronity.pos.store.dto.StoreResponse;
import com.astronity.pos.store.entity.Store;
import org.springframework.stereotype.Component;

@Component
public class StoreMapper {
    public StoreResponse toStoreResponse(Store store) {
        return new StoreResponse(
                store.getId(),
                store.getName(),
                store.getAddress(),
                store.getPhone(),
                store.getTaxId(),
                store.getCurrency(),
                store.getTaxRate(),
                store.getPricesIncludeTax(),
                store.getReceiptHeader(),
                store.getReceiptFooter(),
                store.getPaperSize(),
                store.getReceiptCopies(),
                store.getAutoPrintTicket(),
                store.getAutoPrintReceipt(),
                store.getOpenDrawerOnCash()
        );
    }
}
