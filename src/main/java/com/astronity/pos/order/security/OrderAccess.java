package com.astronity.pos.order.security;

import com.astronity.pos.common.security.PermissionDecision;
import com.astronity.pos.common.security.Permissions;
import com.astronity.pos.common.security.StoreRecord;
import com.astronity.pos.order.dto.OrderRequest;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.exception.OrderNotFoundException;
import com.astronity.pos.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Saving an order needs pos, and a new or changed discount also needs discount. Used by OrderController. */
@Component("orderAccess")
@RequiredArgsConstructor
public class OrderAccess {
    private final Permissions permissions;
    private final OrderRepository orderRepository;

    public PermissionDecision canCreate(OrderRequest request) {
        PermissionDecision pos = permissions.has(request.storeId(), Permissions.POS);
        if (!pos.isGranted() || request.discountOrZero().signum() == 0) {
            return pos;
        }
        return permissions.has(request.storeId(), Permissions.DISCOUNT);
    }

    public PermissionDecision canUpdate(Long id, OrderRequest request) {
        PermissionDecision pos = permissions.hasFor(StoreRecord.order, id, Permissions.POS);
        if (!pos.isGranted() || request.discountOrZero().signum() == 0) {
            return pos;
        }
        Order current = orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
        boolean unchanged = current.getDiscountType() == request.discountType()
                && current.getDiscountValue().compareTo(request.discountOrZero()) == 0;
        return unchanged ? pos : permissions.hasFor(StoreRecord.order, id, Permissions.DISCOUNT);
    }
}
