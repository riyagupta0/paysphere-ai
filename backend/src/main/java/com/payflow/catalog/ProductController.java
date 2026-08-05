package com.payflow.catalog;

import com.payflow.catalog.domain.ProductStatus;
import com.payflow.catalog.dto.CatalogDtos.CreateProductRequest;
import com.payflow.catalog.dto.CatalogDtos.ProductDto;
import com.payflow.catalog.dto.CatalogDtos.UpdateProductRequest;
import com.payflow.catalog.search.ProductSearchService;
import com.payflow.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/products")
@Tag(name = "Products")
@SecurityRequirement(name = "bearer-jwt")
public class ProductController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "Search products (full-text + filters), tenant-scoped")
    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    public PageResponse<ProductDto> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID vendorId,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE));
        var criteria = new ProductSearchService.Criteria(q, categoryId, vendorId, status);
        return productService.search(criteria, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Product details")
    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    public ProductDto get(@PathVariable UUID id) {
        return productService.get(id);
    }

    @PostMapping
    @Operation(summary = "Create a product (status DRAFT)")
    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    public ProductDto create(@Valid @RequestBody CreateProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product")
    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    public ProductDto update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit a product for approval")
    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    public ProductDto submit(@PathVariable UUID id) {
        return productService.submit(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a product (publish to catalog)")
    @PreAuthorize("hasAuthority('PRODUCT_APPROVE')")
    public ProductDto approve(@PathVariable UUID id) {
        return productService.approve(id);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a product")
    @PreAuthorize("hasAuthority('PRODUCT_APPROVE')")
    public ProductDto reject(@PathVariable UUID id) {
        return productService.reject(id);
    }
}
