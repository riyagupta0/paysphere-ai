package com.payflow.catalog;

import com.payflow.catalog.domain.Category;
import com.payflow.catalog.repository.CategoryRepository;
import com.payflow.common.seed.DataSeeder;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds a global category tree (reference data). Idempotent by code. */
@Component
public class CategorySeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(CategorySeeder.class);

    private record Cat(String code, String name, String parentCode) {}

    private static final List<Cat> CATEGORIES = List.of(
            new Cat("IT_HARDWARE", "IT Hardware", null),
            new Cat("ELECTRONICS", "Electronics", null),
            new Cat("OFFICE", "Office Supplies", null),
            new Cat("INDUSTRIAL", "Industrial Equipment", null),
            new Cat("RAW_MATERIALS", "Raw Materials", null),
            new Cat("PACKAGING", "Packaging", null),
            new Cat("SAFETY", "Safety & PPE", null),
            new Cat("FURNITURE", "Furniture", null),
            new Cat("MRO", "MRO Supplies", null),
            new Cat("SERVICES", "Services", null),
            new Cat("IT_LAPTOPS", "Laptops & Desktops", "IT_HARDWARE"),
            new Cat("IT_NETWORK", "Networking", "IT_HARDWARE"),
            new Cat("ELEC_COMPONENTS", "Electronic Components", "ELECTRONICS"),
            new Cat("OFFICE_STATIONERY", "Stationery", "OFFICE"));

    private final CategoryRepository categoryRepository;

    public CategorySeeder(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public String name() {
        return "categories";
    }

    @Override
    @Transactional
    public void seed() {
        // Parents first so children can resolve their parent id.
        CATEGORIES.stream().filter(c -> c.parentCode() == null).forEach(this::upsert);
        CATEGORIES.stream().filter(c -> c.parentCode() != null).forEach(this::upsert);
        log.info("Categories seeded ({} defined).", CATEGORIES.size());
    }

    private void upsert(Cat cat) {
        if (categoryRepository.existsByCode(cat.code())) {
            return;
        }
        Category c = new Category();
        c.setCode(cat.code());
        c.setName(cat.name());
        if (cat.parentCode() != null) {
            categoryRepository.findByCode(cat.parentCode())
                    .ifPresent(parent -> c.setParentId(parent.getId()));
        }
        categoryRepository.save(c);
    }
}
