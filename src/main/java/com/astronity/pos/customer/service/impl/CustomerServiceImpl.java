package com.astronity.pos.customer.service.impl;

import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.mapper.CustomerMapper;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.customer.service.CustomerService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private final CustomerRepository customerRepository;
    private final StoreRepository storeRepository;
    private final CustomerMapper customerMapper;

    @Override
    public CustomerResponse createCustomer(CustomerRequest request) {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));

        Customer customer = Customer.builder()
                .store(store)
                .fullName(request.fullName())
                .email(request.email())
                .phone(request.phone())
                .build();
        Customer savedCustomer = customerRepository.save(customer);
        return customerMapper.toCustomerResponse(savedCustomer);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));

        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));

        customer.setStore(store);
        customer.setFullName(request.fullName());
        customer.setEmail(request.email());
        customer.setPhone(request.phone());

        return customerMapper.toCustomerResponse(customer);
    }

    @Override
    public void deleteCustomer(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));

        customerRepository.delete(customer);
    }

    @Override
    public CustomerResponse getCustomerById(Long id) {
        return customerMapper.toCustomerResponse(
                customerRepository.findById(id).orElseThrow(
                        () -> new CustomerNotFoundException(id)
                )
        );
    }

    @Override
    public Page<CustomerResponse> getCustomers(
            Long storeId,
            String search,
            Pageable pageable
    ) {

        String keyword = search == null || search.isBlank()
                ? null
                : search.trim();

        return customerRepository
                .searchCustomers(storeId, keyword, pageable)
                .map(customerMapper::toCustomerResponse);
    }
}
