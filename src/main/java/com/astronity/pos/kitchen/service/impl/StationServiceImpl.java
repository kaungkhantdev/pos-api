package com.astronity.pos.kitchen.service.impl;

import com.astronity.pos.kitchen.dto.StationOptionResponse;
import com.astronity.pos.kitchen.dto.StationRequest;
import com.astronity.pos.kitchen.dto.StationResponse;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.exception.StationNotFoundException;
import com.astronity.pos.kitchen.mapper.StationMapper;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.kitchen.service.StationService;
import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.PrinterNotFoundException;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.PrinterRepository;
import com.astronity.pos.store.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StationServiceImpl implements StationService {
    private final StationRepository stationRepository;
    private final StoreRepository storeRepository;
    private final PrinterRepository printerRepository;
    private final StationMapper stationMapper;

    @Override
    public StationResponse createStation(StationRequest request)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Printer printer = printerRepository.findById(request.printerId())
                .filter(p -> p.getStore().getId().equals(store.getId()))
                .orElseThrow(() -> new PrinterNotFoundException(request.printerId()));
        Station station = Station.builder()
                .store(store)
                .printer(printer)
                .name(request.name())
                .type(request.type())
                .build();
        Station savedStation = stationRepository.save(station);
        return stationMapper.toStationResponse(savedStation);
    }

    @Override
    @Transactional
    public StationResponse updateStation(Long id, StationRequest request)
    {
        Station existingStation = stationRepository.findById(id)
                .orElseThrow(() -> new StationNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Printer printer = printerRepository.findById(request.printerId())
                .filter(p -> p.getStore().getId().equals(store.getId()))
                .orElseThrow(() -> new PrinterNotFoundException(request.printerId()));

        existingStation.setName(request.name());
        existingStation.setType(request.type());
        existingStation.setStore(store);
        existingStation.setPrinter(printer);

        return stationMapper.toStationResponse(existingStation);
    }

    @Override
    public void deleteStation(Long id) {
        Station station = stationRepository.findById(id)
                .orElseThrow(() -> new StationNotFoundException(id));
        stationRepository.delete(station);
    }

    @Override
    public StationResponse getStationById(Long id) {
        return stationMapper.toStationResponse(
                stationRepository.findById(id)
                        .orElseThrow(() -> new StationNotFoundException(id))
        );
    }

    @Override
    public List<StationResponse> getAllStationsByStoreId(Long storeId) {
        return stationRepository.findAllByStoreId(storeId)
                .stream()
                .map(stationMapper::toStationResponse)
                .toList();
    }

    @Override
    public List<StationOptionResponse> getStationOptionsByStoreId(Long storeId) {
        return stationRepository.findOptionByStoreId(storeId);
    }
}
