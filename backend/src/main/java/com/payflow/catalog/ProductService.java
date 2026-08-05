package com.payflow.catalog;

import com.payflow.catalog.domain.Product;
import com.payflow.catalog.domain.ProductStatus;
import com.payflow.catalog.dto.CatalogDtos.CreateProductRequest;
import com.payflow.catalog.dto.CatalogDtos.ProductDto;
import com.payflow.catalog.dto.CatalogDtos.UpdateProductRequest;
import com.payflow.catalog.repository.CategoryRepository;
import com.payflow.catalog.repository.ProductRepository;
import com.payflow.catalog.search.ProductSearchService;
import com.payflow.common.dto.PageResponse;
import com.payflow.common.error.BusinessRuleException;
import com.payflow.common.error.ConflictException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.repository.VendorRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Product catalog: CRUD, approval state machine and tenant-scoped search. */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final VendorRepository vendorRepository;
    private final CategoryRepository categoryRepository;
    private final ProductSearchService searchService;

    public ProductService(ProductRepository productRepository, VendorRepository vendorRepository,
                          CategoryRepository categoryRepository, ProductSearchService searchService) {
        this.productRepository = productRepository;
        this.vendorRepository = vendorRepository;
        this.categoryRepository = categoryRepository;
        this.searchService = searchService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDto> search(ProductSearchService.Criteria criteria, Pageable pageable) {
        UUID orgId = TenantContext.require();
        Page<Product> page = searchService.search(orgId, criteria, pageable);
        return PageResponse.from(page, toDtos(page.getContent()));
    }

    @Transactional(readOnly = true)
    public ProductDto get(UUID id) {
        return toDto(loadInTenant(id));
    }

    @Transactional
    public ProductDto create(CreateProductRequest request) {
        UUID orgId = TenantContext.require();
        // Vendor must exist within this tenant.
        vendorRepository.findByIdAndOrganizationId(request.vendorId(), orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Vendor", request.vendorId()));
        if (productRepository.existsByOrganizationIdAndSkuIgnoreCase(orgId, request.sku())) {
            throw new ConflictException("A product with this SKU already exists");
        }
        Product product = new Product();
        product.setOrganizationId(orgId);
        product.setVendorId(request.vendorId());
        product.setCategoryId(request.categoryId());
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setTaxRate(orZero(request.taxRate()));
        product.setMoq(orDefault(request.moq(), 1));
        product.setLeadTimeDays(orDefault(request.leadTimeDays(), 7));
        product.setWarrantyMonths(orDefault(request.warrantyMonths(), 0));
        product.setPrimaryImageUrl(request.primaryImageUrl());
        product.setStatus(ProductStatus.DRAFT);
        return toDto(productRepository.save(product));
    }

    @Transactional
    public ProductDto update(UUID id, UpdateProductRequest request) {
        Product product = loadInTenant(id);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategoryId(request.categoryId());
        product.setPrice(request.price());
        product.setTaxRate(orZero(request.taxRate()));
        product.setMoq(orDefault(request.moq(), product.getMoq()));
        product.setLeadTimeDays(orDefault(request.leadTimeDays(), product.getLeadTimeDays()));
        product.setWarrantyMonths(orDefault(request.warrantyMonths(), product.getWarrantyMonths()));
        product.setPrimaryImageUrl(request.primaryImageUrl());
        return toDto(product);
    }

    @Transactional
    public ProductDto submit(UUID id) {
        Product product = loadInTenant(id);
        requireStatus(product, ProductStatus.DRAFT, "Only a DRAFT product can be submitted");
        product.setStatus(ProductStatus.PENDING_APPROVAL);
        return toDto(product);
    }

    @Transactional
    public ProductDto approve(UUID id) {
        Product product = loadInTenant(id);
        requireStatus(product, ProductStatus.PENDING_APPROVAL, "Only a product pending approval can be approved");
        product.setStatus(ProductStatus.APPROVED);
        return toDto(product);
    }

    @Transactional
    public ProductDto reject(UUID id) {
        Product product = loadInTenant(id);
        requireStatus(product, ProductStatus.PENDING_APPROVAL, "Only a product pending approval can be rejected");
        product.setStatus(ProductStatus.REJECTED);
        return toDto(product);
    }

    // ---- helpers ----

    private void requireStatus(Product p, ProductStatus expected, String message) {
        if (p.getStatus() != expected) {
            throw new BusinessRuleException("PRODUCT_INVALID_TRANSITION", message);
        }
    }

    private Product loadInTenant(UUID id) {
        UUID orgId = TenantContext.require();
        return productRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Product", id));
    }

    private static BigDecimal orZero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static int orDefault(Integer v, int fallback) {
        return v == null ? fallback : v;
    }

    private ProductDto toDto(Product p) {
        String vendorName = vendorRepository.findById(p.getVendorId())
                .map(Vendor::getDisplayName).orElse(null);
        String categoryName = p.getCategoryId() == null ? null
                : categoryRepository.findById(p.getCategoryId()).map(c -> c.getName()).orElse(null);
        return map(p, vendorName, categoryName);
    }

    private List<ProductDto> toDtos(List<Product> products) {
        List<UUID> vendorIds = products.stream().map(Product::getVendorId).distinct().toList();
        List<UUID> categoryIds = products.stream()
                .map(Product::getCategoryId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<UUID, String> vendorNames = vendorRepository.findAllById(vendorIds).stream()
                .collect(Collectors.toMap(Vendor::getId, Vendor::getDisplayName));
        Map<UUID, String> categoryNames = categoryRepository.findAllById(categoryIds).stream()
                .collect(Collectors.toMap(c -> c.getId(), c -> c.getName()));
        return products.stream()
                .map(p -> map(p, vendorNames.get(p.getVendorId()),
                        p.getCategoryId() == null ? null : categoryNames.get(p.getCategoryId())))
                .toList();
    }

    private ProductDto map(Product p, String vendorName, String categoryName) {
        return new ProductDto(p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getPrice(), p.getCurrency(), p.getTaxRate(), p.getMoq(), p.getLeadTimeDays(),
                p.getWarrantyMonths(), p.getPrimaryImageUrl(), p.getStatus().name(),
                p.getVendorId(), vendorName, p.getCategoryId(), categoryName);
    }
}
