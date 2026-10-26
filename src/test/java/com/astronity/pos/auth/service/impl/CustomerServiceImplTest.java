package com.astronity.pos.auth.service.impl;

import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.mapper.CustomerMapper;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.customer.service.impl.CustomerServiceImpl;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceImplTest {
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private StoreRepository storeRepository;

    private CustomerServiceImpl customerService;
    private CustomerMapper customerMapper;

    Customer customer;
    Store store;
    CustomerRequest request;

    @BeforeEach
    void setUp() {
        customerMapper = new CustomerMapper();
        customerService = new CustomerServiceImpl(
                customerRepository,
                storeRepository,
                customerMapper
        );
        customer = activeCustomer();
        store = activeStore();
        request = activeRequest();
    }

    @Test
    void createCustomer_success() {
        // Arrange
        when(storeRepository.findById(1L))
                .thenReturn(Optional.of(store));
        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(innovation -> innovation.getArgument(0));

        // Act
        CustomerResponse result = customerService.createCustomer(request);

        // Assert
        ArgumentCaptor<Customer> argument = ArgumentCaptor.forClass(Customer.class);

        verify(customerRepository).save(argument.capture());
        Customer savedCustomer = argument.getValue();

        assertEquals(request.fullName(), savedCustomer.getFullName());
        assertEquals(request.phone(), savedCustomer.getPhone());
        assertEquals(request.email(), savedCustomer.getEmail());
        assertSame(store, savedCustomer.getStore());
    }

    @Test
    void createCustomer_whenStoreNotFound() {
        when(storeRepository.findById(1L))
            .thenReturn(Optional.empty());

        assertThrows(
                StoreNotFoundException.class,
                () -> customerService.createCustomer(request)
        );

        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_success() {
        // Arrange
        Customer existingCustomer = activeCustomer();

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(existingCustomer));

        when(storeRepository.findById(1L))
                .thenReturn(Optional.of(store));

        // Act
        CustomerResponse result = customerService.updateCustomer(1L, request);

        // Assert
        assertEquals(request.fullName(), existingCustomer.getFullName());
        assertEquals(request.phone(), existingCustomer.getPhone());
        assertEquals(request.email(), existingCustomer.getEmail());
        assertSame(store, existingCustomer.getStore());

        assertEquals(request.fullName(), result.fullName());
        assertEquals(request.phone(), result.phone());
        assertEquals(request.email(), result.email());
    }

    @Test
    void updateCustomer_whenCustomerNotFound() {
        when(customerRepository.findById(1L))
            .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.updateCustomer(1L, request)
        );
        verify(customerRepository, never()).save(any());
    }

    @Test
    void deleteCustomer_success() {
        Customer existingCustomer = activeCustomer();
        when(customerRepository.findById(1L))
            .thenReturn(Optional.of(existingCustomer));

        customerService.deleteCustomer(1L);

        verify(customerRepository).delete(existingCustomer);
    }

    private Customer activeCustomer() {
        return Customer.builder()
                .id(1L)
                .fullName("Testing")
                .phone("123456789")
                .email("test@pos.co")
                .build();
    }

    private Store activeStore() {
        return Store.builder()
                .id(1L)
                .name("Testing")
                .phone("123456789")
                .build();
    }


    private CustomerRequest activeRequest() {
        return new CustomerRequest(
                customer.getFullName(),
                customer.getPhone(),
                1L,
                customer.getEmail()
        );
    }
}
