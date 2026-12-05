package com.astronity.pos.order.converter;

import com.astronity.pos.order.enums.OrderItemStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** stores OrderItemStatus as pending | sent | void */
@Converter
public class OrderItemStatusConverter implements AttributeConverter<OrderItemStatus, String> {
    @Override
    public String convertToDatabaseColumn(OrderItemStatus status) {
        return status == null ? null : status.dbValue();
    }

    @Override
    public OrderItemStatus convertToEntityAttribute(String value) {
        return value == null ? null : OrderItemStatus.fromDb(value);
    }
}
