package com.payflow.catalog.repository;

import com.payflow.catalog.domain.Category;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findAllByOrderByName();

    Optional<Category> findByCode(String code);

    boolean existsByCode(String code);
}
