package com.whatsapp.ai.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.whatsapp.ai.catalog.entity.Category;
import com.whatsapp.ai.catalog.repository.CategoryRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public List<Category> getActiveCategories() {
        return categoryRepository.findByActiveTrue();
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found with id: " + id));
    }

    public Category createCategory(Category category) {
        if (category.getName() != null && categoryRepository.findByNameIgnoreCase(category.getName()).isPresent()) {
            throw new RuntimeException("Category already exists with name: " + category.getName());
        }
        return categoryRepository.save(category);
    }

    public Category updateCategory(Long id, Category updatedData) {
        Category existing = getCategoryById(id);

        if (updatedData.getName() != null && !updatedData.getName().equalsIgnoreCase(existing.getName())) {
            if (categoryRepository.findByNameIgnoreCase(updatedData.getName()).isPresent()) {
                throw new RuntimeException("Category already exists with name: " + updatedData.getName());
            }
            existing.setName(updatedData.getName());
        }
        if (updatedData.getDescription() != null) {
            existing.setDescription(updatedData.getDescription());
        }
        if (updatedData.getActive() != null) {
            existing.setActive(updatedData.getActive());
        }

        return categoryRepository.save(existing);
    }

    public void deleteCategory(Long id) {
        getCategoryById(id);
        categoryRepository.deleteById(id);
    }
}