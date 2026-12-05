package com.astronity.pos.customer.mapper;

import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.entity.Customer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class CustomerMapper {
    public CustomerResponse toCustomerResponse(Customer customer, long orderCount) {
        return new CustomerResponse(
                customer.getId(),
                customer.getStore().getId(),
                customer.getStore().getName(),
                customer.getFullName(),
                customer.getPhone(),
                customer.getEmail(),
                orderCount,
                customer.getTotalSpent() == null ? BigDecimal.ZERO : customer.getTotalSpent(),
                customer.getLastVisitAt()
        );
    }
}
