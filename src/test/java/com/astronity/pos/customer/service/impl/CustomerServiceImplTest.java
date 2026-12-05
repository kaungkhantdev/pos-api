package com.astronity.pos.customer.service.impl;

import com.astronity.pos.customer.dto.CustomerRequest;
import com.astronity.pos.customer.dto.CustomerResponse;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.exception.DuplicateCustomerPhoneException;
import com.astronity.pos.customer.mapper.CustomerMapper;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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

        // Act
        CustomerResponse result = customerService.updateCustomer(1L, request);

        // Assert
        assertEquals(request.fullName(), existingCustomer.getFullName());
        assertEquals(request.phone(), existingCustomer.getPhone());
        assertEquals(request.email(), existingCustomer.getEmail());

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

        // past orders become walk-ins instead of blocking the delete
        verify(customerRepository).detachOrders(1L);
        verify(customerRepository).delete(existingCustomer);
    }

    @Test
    void createCustomer_rejectsAPhoneAlreadyUsed() {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        // stored as 081-234-5678; typed without dashes
        when(customerRepository.existsPhone(1L, "0812345678", null)).thenReturn(true);

        var sameNumber = new CustomerRequest("Anong", "0812345678", 1L, null);
        assertThrows(DuplicateCustomerPhoneException.class, () -> customerService.createCustomer(sameNumber));
        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_mayKeepItsOwnPhone() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(activeCustomer()));
        when(customerRepository.existsPhone(1L, "0812345678", 1L)).thenReturn(false);

        assertDoesNotThrow(() -> customerService.updateCustomer(1L, request));
    }

    @Test
    void createCustomer_trimsAndLowercases() {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        CustomerResponse result = customerService.createCustomer(
                new CustomerRequest("  Anong P. ", " 081-234-5678 ", 1L, " Anong@Email.com "));

        assertEquals("Anong P.", result.fullName());
        assertEquals("081-234-5678", result.phone());
        assertEquals("anong@email.com", result.email());
        assertEquals(0, result.orderCount());
    }

    @Test
    void createCustomer_withoutEmailStoresNull() {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        assertNull(customerService.createCustomer(new CustomerRequest("Anong", "081-234-5678", 1L, " ")).email());
    }

    @Test
    void getCustomers_searchesPhoneDigitsOnlyFromThreeDigits() {
        when(customerRepository.searchCustomers(eq(1L), any(), any(), any())).thenReturn(Page.empty());

        customerService.getCustomers(1L, "081-2", PageRequest.of(0, 20));
        verify(customerRepository).searchCustomers(eq(1L), eq("081-2"), eq("0812"), any());

        customerService.getCustomers(1L, "a1", PageRequest.of(0, 20));
        verify(customerRepository).searchCustomers(eq(1L), eq("a1"), isNull(), any());
    }

    @Test
    void getCustomers_addsPaidOrderCounts() {
        Customer c = activeCustomer();
        when(customerRepository.searchCustomers(eq(1L), isNull(), isNull(), any()))
                .thenReturn(new PageImpl<>(List.of(c)));
        when(customerRepository.countPaidOrders(List.of(1L))).thenReturn(List.<Object[]>of(new Object[]{1L, 24L}));

        assertEquals(24, customerService.getCustomers(1L, null, PageRequest.of(0, 20)).getContent().getFirst().orderCount());
    }

    private Customer activeCustomer() {
        return Customer.builder()
                .id(1L)
                .store(Store.builder().id(1L).name("Testing").build())
                .fullName("Testing")
                .phone("081-234-5678")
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
