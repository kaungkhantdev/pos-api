package com.astronity.pos.store.service.impl;

import com.astronity.pos.store.dto.PrinterRequest;
import com.astronity.pos.store.dto.PrinterResponse;
import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.PrinterNotFoundException;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.mapper.PrinterMapper;
import com.astronity.pos.store.repository.PrinterRepository;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.store.service.PrinterService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PrinterServiceImpl implements PrinterService {
    private final PrinterRepository printerRepository;
    private final StoreRepository storeRepository;
    private final PrinterMapper printerMapper;


    @Override
    public List<PrinterResponse> getAllPrintersByStoreId(Long storeId)
    {
        storeRepository.findById(storeId).orElseThrow(() -> new StoreNotFoundException(storeId));
        return printerRepository.findAllByStoreId(storeId)
                .stream()
                .map(printerMapper::toPrinterResponse)
                .toList();
    };

    @Override
    public PrinterResponse createPrinter(PrinterRequest request) {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Printer printer = Printer.builder()
                .name(request.name())
                .connection(request.connection())
                .store(store)
                .purpose(request.purpose())
                .build();
        return printerMapper.toPrinterResponse(printerRepository.save(printer));
    }

    @Override
    @Transactional
    public PrinterResponse updatePrinter(Long id, PrinterRequest request) {
        Printer printer = printerRepository.findById(id)
                .orElseThrow(() -> new PrinterNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));

        printer.setName(request.name());
        printer.setConnection(request.connection());
        printer.setStore(store);
        printer.setPurpose(request.purpose());
        return printerMapper.toPrinterResponse(printer);
    }

    @Override
    public void deletePrinter(Long id) {
        Printer printer = printerRepository.findById(id)
                .orElseThrow(() -> new PrinterNotFoundException(id));
        printerRepository.delete(printer);
    }

    @Override
    public PrinterResponse getPrinterById(Long id) {
        return printerMapper.toPrinterResponse(
                printerRepository.findById(id)
                        .orElseThrow(() -> new PrinterNotFoundException(id))
        );
    }
}
