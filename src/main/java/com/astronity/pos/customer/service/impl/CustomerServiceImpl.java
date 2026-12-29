package com.astronity.pos.customer.service.impl;

import com.astronity.pos.customer.dto.CustomerOrderResponse;
import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.exception.DuplicateCustomerPhoneException;
import com.astronity.pos.customer.mapper.CustomerMapper;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.customer.service.CustomerService;
import com.astronity.pos.order.enums.OrderItemStatus;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private final CustomerRepository customerRepository;
    private final StoreRepository storeRepository;
    private final CustomerMapper customerMapper;

    /** "081-234 5678" → "0812345678" */
    static String digits(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Override
    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        checkPhone(store.getId(), request.phone(), null);

        Customer customer = Customer.builder()
                .store(store)
                .fullName(request.fullName().trim())
                .phone(request.phone().trim())
                .email(blankToNull(request.email()) == null ? null : request.email().trim().toLowerCase())
                .totalSpent(BigDecimal.ZERO)
                .build();
        return customerMapper.toCustomerResponse(customerRepository.save(customer), 0);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = find(id);
        // a customer stays in the store it was created in
        checkPhone(customer.getStore().getId(), request.phone(), id);

        customer.setFullName(request.fullName().trim());
        customer.setPhone(request.phone().trim());
        customer.setEmail(blankToNull(request.email()) == null ? null : request.email().trim().toLowerCase());
        return customerMapper.toCustomerResponse(customer, orderCount(id));
    }

    @Override
    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = find(id);
        // past orders stay (as walk-ins), so sales reports don't change
        customerRepository.detachOrders(id);
        customerRepository.delete(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        return customerMapper.toCustomerResponse(find(id), orderCount(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerResponse> getCustomers(Long storeId, String search, Pageable pageable) {
        String keyword = blankToNull(search);
        String searchDigits = keyword == null ? null : digits(keyword);
        // phone matching needs at least 3 digits, or "1" would match almost everyone
        if (searchDigits != null && searchDigits.length() < 3) {
            searchDigits = null;
        }
        Page<Customer> page = customerRepository.searchCustomers(storeId, keyword, searchDigits, pageable);

        Map<Long, Long> counts = new HashMap<>();
        List<Long> ids = page.getContent().stream().map(Customer::getId).toList();
        if (!ids.isEmpty()) {
            for (Object[] row : customerRepository.countPaidOrders(ids)) {
                counts.put((Long) row[0], (Long) row[1]);
            }
        }
        return page.map(c -> customerMapper.toCustomerResponse(c, counts.getOrDefault(c.getId(), 0L)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerOrderResponse> getCustomerOrders(Long id, Pageable pageable) {
        find(id);
        return customerRepository.findPaidOrders(id, OrderItemStatus.void_, pageable);
    }

    private Customer find(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    private long orderCount(Long id) {
        return customerRepository.countPaidOrders(List.of(id)).stream()
                .findFirst().map(row -> (Long) row[1]).orElse(0L);
    }

    private void checkPhone(Long storeId, String phone, Long excludeId) {
        if (customerRepository.existsPhone(storeId, digits(phone), excludeId)) {
            throw new DuplicateCustomerPhoneException(phone.trim());
        }
    }
}
