package com.astronity.pos.table.service.impl;

import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.dto.DiningTableRequest;
import com.astronity.pos.table.dto.DiningTableResponse;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.exception.DiningTableNotFoundException;
import com.astronity.pos.table.mapper.DiningTableMapper;
import com.astronity.pos.table.repository.DiningTableRepository;
import com.astronity.pos.table.service.DiningTableService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DiningTableServiceImpl implements DiningTableService {
    private final DiningTableRepository diningTableRepository;
    private final StoreRepository storeRepository;
    private final CustomerRepository customerRepository;
    private final DiningTableMapper dinningTableMapper;

    @Override
    public DiningTableResponse createDiningTable(DiningTableRequest request)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));

        DiningTable diningTable = DiningTable.builder()
                .store(store)
                .name(request.name())
                .section(request.section())
                .seat(request.seat())
                .posX(request.posX())
                .posY(request.psxY())
                .build();

        DiningTable savedDinningTable = diningTableRepository.save(diningTable);
        return dinningTableMapper.toDiningTableResponse(savedDinningTable);
    }

    @Override
    @Transactional
    public DiningTableResponse updateDiningTable(Long id, DiningTableRequest request)
    {
        DiningTable diningTable = diningTableRepository.findById(id)
                .orElseThrow(() -> new DiningTableNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));

        diningTable.setName(request.name());
        diningTable.setStatus(request.status());
        diningTable.setSection(request.section());
        diningTable.setSeat(request.seat());
        diningTable.setPosX(request.posX());
        diningTable.setPosY(request.psxY());
        diningTable.setStore(store);

        return dinningTableMapper.toDiningTableResponse(diningTable);
    }

    @Override
    public void deleteDiningTable(Long id) {
        DiningTable diningTable = diningTableRepository.findById(id)
                .orElseThrow(() -> new DiningTableNotFoundException(id));
        diningTableRepository.delete(diningTable);
    }

    @Override
    public DiningTableResponse getDiningTableById(Long id)
    {
        return dinningTableMapper.toDiningTableResponse(
                diningTableRepository.findById(id).orElseThrow(() -> new DiningTableNotFoundException(id))
        );
    }
}
