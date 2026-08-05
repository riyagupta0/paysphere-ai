package com.payflow.catalog;

import com.payflow.catalog.dto.CatalogDtos.CategoryDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/categories")
@Tag(name = "Categories")
@SecurityRequirement(name = "bearer-jwt")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "List product categories")
    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    public List<CategoryDto> list() {
        return categoryService.list();
    }
}
