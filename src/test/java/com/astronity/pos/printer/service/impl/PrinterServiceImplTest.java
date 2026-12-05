package com.astronity.pos.printer.service.impl;

import com.astronity.pos.store.dto.PrinterRequest;
import com.astronity.pos.store.dto.PrinterResponse;
import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.enums.PrinterConnection;
import com.astronity.pos.store.enums.PrinterPurpose;
import com.astronity.pos.store.exception.PrinterNotFoundException;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.mapper.PrinterMapper;
import com.astronity.pos.store.repository.PrinterRepository;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.store.service.impl.PrinterServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PrinterServiceImplTest {
    @Mock
    private PrinterRepository printerRepository;
    @Mock
    private StoreRepository storeRepository;

    private PrinterServiceImpl printerService;
    private Store store;
    private Printer printer;
    private PrinterRequest printerRequest;
    private PrinterMapper printerMapper;

    @BeforeEach
    public void setUp() {
        printerMapper = new PrinterMapper();
        printerService = new PrinterServiceImpl(printerRepository, storeRepository, printerMapper);

        printer = activePrinter();
        store = activeStore();
        printerRequest = activePrinterRequest();
    }

    @Test
    public void createPrinter_failStoreNotFound()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> printerService.createPrinter(printerRequest)
        );
    }

    @Test
    public void createPrinter_success()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(printerRepository.save(any(Printer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        PrinterResponse result = printerService.createPrinter(printerRequest);
        ArgumentCaptor<Printer> captor = ArgumentCaptor.forClass(Printer.class);
        verify(printerRepository).save(captor.capture());
        Printer savedPrinter = captor.getValue();

        assertEquals(printerRequest.connection(), savedPrinter.getConnection());
        assertEquals(printerRequest.name(), savedPrinter.getName());
        assertSame(store, savedPrinter.getStore());
    }

    @Test
    public void updatePrinter_failNotFound()
    {
        when(printerRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                PrinterNotFoundException.class,
                () -> printerService.updatePrinter(1L, printerRequest)
        );
    }

    @Test
    public void updatePrinter_success()
    {
        Printer existingPrinter = activePrinter();
        when(printerRepository.findById(1L)).thenReturn(Optional.of(existingPrinter));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        PrinterResponse result = printerService.updatePrinter(1L, printerRequest);

        assertEquals(existingPrinter.getName(), printerRequest.name());
        assertEquals(existingPrinter.getConnection(), printerRequest.connection());
        assertEquals(existingPrinter.getName(), printerRequest.name());
        assertSame(store, existingPrinter.getStore());
    }

    @Test
    public void delete_success()
    {
        when(printerRepository.findById(1L)).thenReturn(Optional.of(printer));
        printerService.deletePrinter(1L);
    }

    private PrinterRequest activePrinterRequest() {
        return new PrinterRequest(
                1L,
                "Testing",
                PrinterConnection.usb,
                PrinterPurpose.kitchen
        );
    }

    private Printer activePrinter()
    {
        return Printer.builder()
                .id(1L)
                .name("Active")
                .build();
    }

    private Store activeStore()
    {
        return Store.builder()
                .id(1L)
                .name("Active")
                .build();
    }
}
