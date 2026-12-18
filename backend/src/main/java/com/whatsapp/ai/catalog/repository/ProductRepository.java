package com.whatsapp.ai.catalog.repository;
import com.whatsapp.ai.catalog.entity.Product;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategoryId(Long categoryId);
    List<Product> findByAvailableTrue();
    List<Product> findByNameContainingIgnoreCase(String name); // 
}
