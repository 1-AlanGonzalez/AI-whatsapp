package com.whatsapp.ai.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.whatsapp.ai.catalog.entity.Product;
import com.whatsapp.ai.catalog.repository.CategoryRepository;
import com.whatsapp.ai.catalog.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product searchProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }

    public List<Product> searchProductByName(String name) {
    return productRepository.findByNameContainingIgnoreCase(name);
}

    public List<Product> getAvailableProducts() {
        return productRepository.findByAvailableTrue();
    }

    public Product createProduct(Product product) {
        boolean categoryExists = categoryRepository.existsById(product.getCategoryId());
        if (!categoryExists) {
            throw new RuntimeException("Category not found with id: " + product.getCategoryId());
        }
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product updatedData) {
        Product existing = searchProductById(id);

        if (updatedData.getCategoryId() != null) {
            if (!categoryRepository.existsById(updatedData.getCategoryId())) {
                throw new RuntimeException("Category not found with id: " + updatedData.getCategoryId());
            }
            existing.setCategoryId(updatedData.getCategoryId());
        }
        if (updatedData.getName() != null) {
            existing.setName(updatedData.getName());
        }
        if (updatedData.getDescription() != null) {
            existing.setDescription(updatedData.getDescription());
        }
        if (updatedData.getPrice() != null) {
            existing.setPrice(updatedData.getPrice());
        }
        if (updatedData.getAvailable() != null) {
            existing.setAvailable(updatedData.getAvailable());
        }
        if (updatedData.getStock() != null) {
            existing.setStock(updatedData.getStock());
        }

        return productRepository.save(existing);
    }

    public void deleteProduct(Long id) {
        searchProductById(id);
        productRepository.deleteById(id);
    }

   
}