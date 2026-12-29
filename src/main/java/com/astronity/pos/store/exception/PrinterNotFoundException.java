package com.astronity.pos.store.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class PrinterNotFoundException extends NotFoundException {
    public PrinterNotFoundException(Long id) {
        super("PRINTER_NOT_FOUND", "Printer Id " + id + " not found");
    }
}
