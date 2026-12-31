package com.astronity.pos.kitchen.service.impl;

import com.astronity.pos.kitchen.dto.StationRequest;
import com.astronity.pos.kitchen.dto.StationResponse;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.exception.StationNotFoundException;
import com.astronity.pos.kitchen.mapper.StationMapper;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.PrinterNotFoundException;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.PrinterRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class StationServiceImplTest {
    @Mock
    private StationRepository stationRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private PrinterRepository printerRepository;

    private StationServiceImpl stationService;
    private StationMapper stationMapper;
    private Printer printer;
    private Store store;
    private Station station;
    private StationRequest request;

    @BeforeEach
    public void setUp() {
        stationMapper = new StationMapper();
        stationService = new StationServiceImpl(
                stationRepository,
                storeRepository,
                printerRepository,
                stationMapper
        );
        station = activeStation();
        printer = activePrinter();
        store = activeStore();
        request = activeStationRequest();
    }

    @Test
    public void createStation_successCreation() {
        when(storeRepository.findById(request.storeId()))
            .thenReturn(Optional.of(store));
        when(printerRepository.findById(request.printerId()))
            .thenReturn(Optional.of(printer));
        when(stationRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StationResponse result = stationService.createStation(request);

        ArgumentCaptor<Station> captor = ArgumentCaptor.forClass(Station.class);
        verify(stationRepository).save(captor.capture());

        Station savedStation = captor.getValue();

        assertEquals(request.name(), savedStation.getName());
        assertEquals(request.type(), savedStation.getType());
        assertSame(store, savedStation.getStore());
        assertSame(printer, savedStation.getPrinter());
    }

    @Test
    public void createStation_failStoreNotFound()
    {
        when(storeRepository.findById(request.storeId()))
            .thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> stationService.createStation(request)
        );
    }

    @Test
    public void createStation_failPrinterNotFound()
    {
        when(storeRepository.findById(request.storeId()))
            .thenReturn(Optional.of(store));
        when(printerRepository.findById(request.printerId()))
            .thenReturn(Optional.empty());
        assertThrows(
                PrinterNotFoundException.class,
                () -> stationService.createStation(request)
        );
    }

    @Test
    public void updateStation_successUpdate()
    {
        Station existingStation = activeStation();
        when(stationRepository.findById(request.storeId()))
            .thenReturn(Optional.of(existingStation));
        when(storeRepository.findById(request.storeId()))
            .thenReturn(Optional.of(store));
        when(printerRepository.findById(request.printerId()))
            .thenReturn(Optional.of(printer));

        StationResponse result = stationService.updateStation(1L, request);

        assertEquals(request.name(), existingStation.getName());
        assertEquals(request.type(), existingStation.getType());
        assertSame(store, existingStation.getStore());
        assertSame(printer, existingStation.getPrinter());
    }

    @Test
    public void updateStation_failNotFound()
    {
        when(stationRepository.findById(request.storeId()))
                .thenReturn(Optional.empty());
        assertThrows(
                StationNotFoundException.class,
                () -> stationService.updateStation(1L, request)
        );
    }


    @Test
    public void updateStation_failStoreNotFound()
    {
        Station existingStation = activeStation();
        when(stationRepository.findById(request.storeId()))
                .thenReturn(Optional.of(existingStation));
        when(storeRepository.findById(request.storeId()))
                .thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> stationService.updateStation(1L, request)
        );
    }

    @Test
    public void updateStation_failPrinterNotFound()
    {
        Station existingStation = activeStation();
        when(stationRepository.findById(request.storeId()))
                .thenReturn(Optional.of(existingStation));
        when(storeRepository.findById(request.storeId()))
                .thenReturn(Optional.of(store));
        when(printerRepository.findById(request.printerId()))
                .thenReturn(Optional.empty());
        assertThrows(
                PrinterNotFoundException.class,
                () -> stationService.updateStation(1L, request)
        );
    }

    @Test
    public void deleteStation_successDelete()
    {
        when(stationRepository.findById(1L))
            .thenReturn(Optional.of(station));
        stationService.deleteStation(1L);
        verify(stationRepository).delete(station);
    }

    @Test
    public void deleteStation_failNotFound()
    {
        when(stationRepository.findById(request.storeId()))
                .thenReturn(Optional.empty());
        assertThrows(
                StationNotFoundException.class,
                () -> stationService.deleteStation(1L)
        );
    }

    private StationRequest activeStationRequest() {
        return new StationRequest(
                1L,
                "Station",
                "Bar",
                1L
        );
    }

    private Station activeStation ()
    {
        return Station.builder()
                .id(1L)
                .name("ActiveStation")
                .type("ActiveStation")
                .build();
    };

    private Store activeStore ()
    {
        return Store.builder()
                .id(1L)
                .name("ActiveStore")
                .build();
    };

    private Printer activePrinter ()
    {
        return Printer.builder()
                .id(1L)
                .store(Store.builder().id(1L).build())
                .name("ActivePrinter")
                .build();
    };


}
