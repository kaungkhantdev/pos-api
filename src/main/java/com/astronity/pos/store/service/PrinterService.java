package com.astronity.pos.store.service;

import com.astronity.pos.store.dto.PrinterRequest;
import com.astronity.pos.store.dto.PrinterResponse;

import java.util.List;

public interface PrinterService {
    PrinterResponse createPrinter(PrinterRequest request);
    PrinterResponse updatePrinter(Long id, PrinterRequest request);
    void deletePrinter(Long id);
    PrinterResponse getPrinterById(Long id);
    List<PrinterResponse> getAllPrintersByStoreId(Long storeId);
}
