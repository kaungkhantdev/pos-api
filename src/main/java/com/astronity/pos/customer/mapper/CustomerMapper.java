package com.astronity.pos.customer.mapper;

import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.entity.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {
    public CustomerResponse toCustomerResponse(Customer customer) {
        return new CustomerResponse(
                customer.getFullName(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getTotalSpent(),
                customer.getLastVisitAt()
        );
    }
}
