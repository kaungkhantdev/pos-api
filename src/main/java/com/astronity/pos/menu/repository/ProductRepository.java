package com.astronity.pos.menu.repository;

import com.astronity.pos.menu.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
