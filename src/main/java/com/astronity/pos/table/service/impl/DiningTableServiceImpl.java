package com.astronity.pos.table.service.impl;

import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.customer.repository.CustomerRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.table.dto.DiningTableRequest;
import com.astronity.pos.table.dto.DiningTableResponse;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.exception.DiningTableNotFoundException;
import com.astronity.pos.table.mapper.DinningTableMapper;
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
    private final DinningTableMapper dinningTableMapper;

    @Override
    public DiningTableResponse createDiningTable(DiningTableRequest diningTableRequest)
    {
        Store store = storeRepository.findById(diningTableRequest.storeId())
                .orElseThrow(() -> new StoreNotFoundException(diningTableRequest.storeId()));

        DiningTable diningTable = DiningTable.builder()
                .store(store)
                .name(diningTableRequest.name())
                .section(diningTableRequest.section())
                .seat(diningTableRequest.seat())
                .posX(diningTableRequest.posX())
                .posY(diningTableRequest.psxY())
                .build();

        DiningTable savedDinningTable = diningTableRepository.save(diningTable);
        return dinningTableMapper.toDiningTableResponse(savedDinningTable);
    }

    @Override
    @Transactional
    public DiningTableResponse updateDiningTable(Long id, DiningTableRequest diningTableRequest)
    {
        DiningTable diningTable = diningTableRepository.findById(id)
                .orElseThrow(() -> new DiningTableNotFoundException(id));
        Store store = storeRepository.findById(diningTableRequest.storeId())
                .orElseThrow(() -> new StoreNotFoundException(diningTableRequest.storeId()));

        diningTable.setName(diningTableRequest.name());
        diningTable.setStatus(diningTableRequest.status());
        diningTable.setSection(diningTableRequest.section());
        diningTable.setSeat(diningTableRequest.seat());
        diningTable.setPosX(diningTableRequest.posX());
        diningTable.setPosY(diningTableRequest.psxY());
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
