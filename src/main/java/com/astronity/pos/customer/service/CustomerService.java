package com.astronity.pos.customer.service;

import com.astronity.pos.customer.dto.CustomerOrderResponse;
import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CustomerService {
    CustomerResponse createCustomer(CustomerRequest request);
    CustomerResponse updateCustomer(Long id, CustomerRequest request);
    void deleteCustomer(Long id);
    CustomerResponse getCustomerById(Long id);
    Page<CustomerResponse> getCustomers(Long storeId, String search, Pageable pageable);
    Page<CustomerOrderResponse> getCustomerOrders(Long id, Pageable pageable);
}
