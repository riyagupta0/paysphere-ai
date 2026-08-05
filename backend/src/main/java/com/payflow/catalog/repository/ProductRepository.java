package com.payflow.catalog.repository;

import com.payflow.catalog.domain.Product;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByOrganizationIdAndSkuIgnoreCase(UUID organizationId, String sku);

    /**
     * Tenant-scoped product search. Optional filters are ignored when null; the
     * free-text term `q` matches against the generated tsvector (PostgreSQL FTS).
     * Casts guard against Postgres null-parameter type inference on native queries.
     */
    @Query(value = """
            SELECT * FROM products p
            WHERE p.organization_id = :orgId
              AND (CAST(:status AS varchar) IS NULL OR p.status = CAST(:status AS varchar))
              AND (CAST(:categoryId AS uuid) IS NULL OR p.category_id = CAST(:categoryId AS uuid))
              AND (CAST(:vendorId AS uuid) IS NULL OR p.vendor_id = CAST(:vendorId AS uuid))
              AND (CAST(:q AS varchar) IS NULL OR p.search_vector @@ plainto_tsquery('english', CAST(:q AS varchar)))
            ORDER BY p.name
            """,
            countQuery = """
            SELECT count(*) FROM products p
            WHERE p.organization_id = :orgId
              AND (CAST(:status AS varchar) IS NULL OR p.status = CAST(:status AS varchar))
              AND (CAST(:categoryId AS uuid) IS NULL OR p.category_id = CAST(:categoryId AS uuid))
              AND (CAST(:vendorId AS uuid) IS NULL OR p.vendor_id = CAST(:vendorId AS uuid))
              AND (CAST(:q AS varchar) IS NULL OR p.search_vector @@ plainto_tsquery('english', CAST(:q AS varchar)))
            """,
            nativeQuery = true)
    Page<Product> search(@Param("orgId") UUID orgId,
                         @Param("status") String status,
                         @Param("categoryId") String categoryId,
                         @Param("vendorId") String vendorId,
                         @Param("q") String q,
                         Pageable pageable);
}
