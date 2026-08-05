package com.payflow.common.seed;

import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Runs all registered {@link DataSeeder}s in order at startup, but only when
 * {@code app.seed.enabled=true}. No seeders are registered in Phase 1; each later
 * phase adds its own. This keeps demo data regenerable via a single switch.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    private final List<DataSeeder> seeders;

    public SeedRunner(List<DataSeeder> seeders) {
        this.seeders = seeders;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (seeders.isEmpty()) {
            log.info("Seeding enabled but no DataSeeder beans registered yet.");
            return;
        }
        seeders.stream()
                .sorted(Comparator.comparingInt(DataSeeder::order))
                .forEach(seeder -> {
                    log.info("Seeding: {}", seeder.name());
                    seeder.seed();
                });
        log.info("Seeding complete ({} seeder(s)).", seeders.size());
    }
}
