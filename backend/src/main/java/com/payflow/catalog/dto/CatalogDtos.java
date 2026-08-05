package com.payflow.catalog.dto;

import com.payflow.catalog.domain.Category;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public final class CatalogDtos {

    private CatalogDtos() {}

    public record CategoryDto(UUID id, UUID parentId, String code, String name) {
        public static CategoryDto from(Category c) {
            return new CategoryDto(c.getId(), c.getParentId(), c.getCode(), c.getName());
        }
    }

    public record ProductDto(
            UUID id, String sku, String name, String description,
            BigDecimal price, String currency, BigDecimal taxRate,
            int moq, int leadTimeDays, int warrantyMonths, String primaryImageUrl,
            String status,
            UUID vendorId, String vendorName,
            UUID categoryId, String categoryName) {}

    public record CreateProductRequest(
            @NotNull UUID vendorId,
            UUID categoryId,
            @NotBlank @Size(max = 60) String sku,
            @NotBlank @Size(max = 200) String name,
            String description,
            @NotNull @DecimalMin("0.0") BigDecimal price,
            @DecimalMin("0.0") BigDecimal taxRate,
            @Min(1) Integer moq,
            @Min(0) Integer leadTimeDays,
            @Min(0) Integer warrantyMonths,
            @Size(max = 500) String primaryImageUrl) {}

    public record UpdateProductRequest(
            @NotBlank @Size(max = 200) String name,
            String description,
            UUID categoryId,
            @NotNull @DecimalMin("0.0") BigDecimal price,
            @DecimalMin("0.0") BigDecimal taxRate,
            @Min(1) Integer moq,
            @Min(0) Integer leadTimeDays,
            @Min(0) Integer warrantyMonths,
            @Size(max = 500) String primaryImageUrl) {}
}
