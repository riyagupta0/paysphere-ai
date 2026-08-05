package com.payflow.catalog;

import com.payflow.catalog.dto.CatalogDtos.CategoryDto;
import com.payflow.catalog.repository.CategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read access to the global category tree (reference data). */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> list() {
        return categoryRepository.findAllByOrderByName().stream()
                .map(CategoryDto::from)
                .toList();
    }
}
