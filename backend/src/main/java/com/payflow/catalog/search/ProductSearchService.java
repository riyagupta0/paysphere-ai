package com.payflow.catalog.search;

import com.payflow.catalog.domain.Product;
import com.payflow.catalog.domain.ProductStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Abstraction over product search so the backing engine can change (PostgreSQL FTS
 * now; Elasticsearch/OpenSearch later) without touching callers.
 */
public interface ProductSearchService {

    record Criteria(String query, UUID categoryId, UUID vendorId, ProductStatus status) {}

    Page<Product> search(UUID organizationId, Criteria criteria, Pageable pageable);
}
