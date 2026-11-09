package com.astronity.pos.store.repository;

import com.astronity.pos.store.entity.Printer;
import org.springframework.data.repository.CrudRepository;

public interface PrinterRepository extends CrudRepository<Printer, Long> {
}
