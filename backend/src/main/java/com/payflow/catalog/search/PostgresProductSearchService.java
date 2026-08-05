package com.payflow.catalog.search;

import com.payflow.catalog.domain.Product;
import com.payflow.catalog.repository.ProductRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** PostgreSQL full-text search implementation (zero-cost default). */
@Service
public class PostgresProductSearchService implements ProductSearchService {

    private final ProductRepository productRepository;

    public PostgresProductSearchService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public Page<Product> search(UUID organizationId, Criteria criteria, Pageable pageable) {
        String q = StringUtils.hasText(criteria.query()) ? criteria.query().trim() : null;
        String status = criteria.status() == null ? null : criteria.status().name();
        String categoryId = criteria.categoryId() == null ? null : criteria.categoryId().toString();
        String vendorId = criteria.vendorId() == null ? null : criteria.vendorId().toString();
        return productRepository.search(organizationId, status, categoryId, vendorId, q, pageable);
    }
}
