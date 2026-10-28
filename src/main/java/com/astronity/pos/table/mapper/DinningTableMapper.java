package com.astronity.pos.table.mapper;

import com.astronity.pos.table.dto.DiningTableResponse;
import com.astronity.pos.table.entity.DiningTable;
import org.springframework.stereotype.Component;

@Component
public class DinningTableMapper {
    public DiningTableResponse toDiningTableResponse(DiningTable diningTable) {
        return new DiningTableResponse(
                diningTable.getId(),
                diningTable.getStore().getId(),
                diningTable.getStore().getName(),
                diningTable.getName(),
                diningTable.getSection(),
                diningTable.getSeat(),
                diningTable.getStatus(),
                diningTable.getReservedFor(),
                diningTable.getPosX(),
                diningTable.getPosY()
        );
    }
}
