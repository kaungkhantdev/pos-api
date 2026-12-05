package com.astronity.pos.table.mapper;

import com.astronity.pos.order.entity.Order;
import com.astronity.pos.table.dto.DiningTableResponse;
import com.astronity.pos.table.dto.TableOrderSummary;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.enums.TableSection;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class DiningTableMapper {
    public DiningTableResponse toDiningTableResponse(DiningTable table, Order openOrder) {
        var customer = table.getReservedCustomer();
        return new DiningTableResponse(
                table.getId(),
                table.getStore().getId(),
                table.getName(),
                section(table.getSection()),
                seats(table.getSeat()),
                table.getStatus(),
                table.getReservedFor(),
                customer == null ? null : customer.getId(),
                customer == null ? null : customer.getFullName(),
                table.getPosX(),
                table.getPosY(),
                openOrder == null ? null : summary(openOrder)
        );
    }

    public TableOrderSummary summary(Order order) {
        return new TableOrderSummary(
                order.getId(),
                order.getOrderNo(),
                order.getGuests(),
                order.getTotal(),
                order.getOpenedAt(),
                // the host (holding the bill) first: the table with the lowest id
                order.getTables().stream().map(DiningTable::getId).sorted(Comparator.naturalOrder()).toList()
        );
    }

    /** sections saved before keys were used ("Main Hall") still map */
    static TableSection section(String value) {
        if (value == null) return TableSection.main_hall;
        String key = value.trim().toLowerCase().replace(' ', '_');
        for (TableSection s : TableSection.values()) {
            if (s.name().equals(key)) return s;
        }
        return TableSection.main_hall;
    }

    /** dining_tables.seat is text; "4" → 4 */
    static int seats(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
