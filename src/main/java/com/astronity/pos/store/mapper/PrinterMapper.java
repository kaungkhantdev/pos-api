package com.astronity.pos.store.mapper;

import com.astronity.pos.store.dto.PrinterResponse;
import com.astronity.pos.store.entity.Printer;
import org.springframework.stereotype.Component;

@Component
public class PrinterMapper {
    public PrinterResponse toPrinterResponse(Printer printer) {
        return new PrinterResponse(
                printer.getId(),
                printer.getStore().getId(),
                printer.getStore().getName(),
                printer.getName(),
                printer.getConnection(),
                printer.getPurpose()
        );
    }
}
