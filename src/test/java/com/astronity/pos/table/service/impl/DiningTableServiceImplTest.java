package com.astronity.pos.table.service.impl;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.dto.DiningTableRequest;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.enums.DiningTableStatus;
import com.astronity.pos.table.exception.DiningTableNotFoundException;
import com.astronity.pos.table.mapper.DinningTableMapper;
import com.astronity.pos.table.repository.DiningTableRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class DiningTableServiceImplTest {
    @Mock
    private DiningTableRepository diningTableRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private CustomerRepository customerRepository;

    private DiningTableServiceImpl diningTableService;
    private DinningTableMapper dinningTableMapper;
    private DiningTable diningTable;
    private DiningTableRequest diningTableRequest;
    private Store store;
    private Customer customer;

    @BeforeEach
    public void setUp() {
        dinningTableMapper = new DinningTableMapper();
        diningTableService = new DiningTableServiceImpl(
                diningTableRepository,
                storeRepository,
                customerRepository,
                dinningTableMapper
        );

        diningTable = activeDiningTable();
        diningTableRequest = diningTableRequest();
        store = activeStore();
        customer = activeCustomer();
    }

    @Test
    public void createDiningTable_successSaveRequest()
    {
        // Arrange
        when(storeRepository.findById(diningTableRequest.storeId()))
                .thenReturn(Optional.of(store));
        when(diningTableRepository.save(any(DiningTable.class)))
                .thenAnswer(innovation -> innovation.getArgument(0));

        // Act
        diningTableService.createDiningTable(diningTableRequest);

        // Assert
        ArgumentCaptor<DiningTable> argument = ArgumentCaptor.forClass(DiningTable.class);
        verify(diningTableRepository).save(argument.capture());
        DiningTable diningTable = argument.getValue();

        assertEquals(diningTableRequest.name(), diningTable.getName());
        assertEquals(diningTableRequest.seat(), diningTable.getSeat());
        assertEquals(diningTableRequest.section(), diningTable.getSection());
        assertSame(store, diningTable.getStore());

    }

    @Test
    public void createDiningTable_failNotFoundStore()
    {
        when(storeRepository.findById(diningTableRequest.storeId()))
            .thenReturn(Optional.empty());

        assertThrows(
                StoreNotFoundException.class,
                () -> diningTableService.createDiningTable(diningTableRequest)
        );
    }


    @Test
    public void updateDiningTable_successUpdateRequest()
    {
        DiningTable existingDiningTable = activeDiningTable();

        when(diningTableRepository.findById(1L))
            .thenReturn(Optional.of(existingDiningTable));
        when(storeRepository.findById(diningTableRequest.storeId()))
                .thenReturn(Optional.of(store));

        diningTableService.updateDiningTable(1L, diningTableRequest);

        assertEquals(diningTableRequest.name(), existingDiningTable.getName());
        assertEquals(diningTableRequest.seat(), existingDiningTable.getSeat());
        assertEquals(diningTableRequest.section(), existingDiningTable.getSection());
        assertSame(store, existingDiningTable.getStore());
    }

    @Test
    public void updateDiningTable_failNotFoundDiningTable()
    {
        when(diningTableRepository.findById(1L))
            .thenReturn(Optional.empty());

        assertThrows(
                DiningTableNotFoundException.class,
                () -> diningTableService.updateDiningTable(1L, diningTableRequest)
        );
    }

    @Test
    public void deleteDiningTable_successDeleteRequest()
    {
        DiningTable existingDiningTable = activeDiningTable();
        when(diningTableRepository.findById(1L))
            .thenReturn(Optional.of(existingDiningTable));

        diningTableService.deleteDiningTable(1L);
        verify(diningTableRepository).delete(existingDiningTable);
    }

    @Test
    public void deleteDinningTable_failNotFoundDinningTable()
    {
        when(diningTableRepository.findById(1L))
            .thenReturn(Optional.empty());

        assertThrows(
                DiningTableNotFoundException.class,
                () -> diningTableService.deleteDiningTable(1L)
        );
    }

    private DiningTableRequest diningTableRequest()
    {
        return new DiningTableRequest(
                1L,
                1L,
                "Testing",
                "Testing Section",
                DiningTableStatus.AVAILABLE,
                "Testing seat",
                LocalDateTime.now(),
                3,
                2
        );
    }

    private DiningTable activeDiningTable() {
        return DiningTable.builder()
                .id(1L)
                .name("Testing")
                .section("Testing")
                .seat("Testing")
                .build();
    }

    private Store activeStore() {
        return Store.builder()
                .id(1L)
                .name("Testing")
                .build();
    }

    private Customer activeCustomer() {
        return Customer.builder()
                .id(1L)
                .fullName("Testing")
                .email("test@email.com")
                .build();
    }
}