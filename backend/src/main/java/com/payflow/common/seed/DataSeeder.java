package com.payflow.common.seed;

/**
 * Extension point for synthetic demo data. Each business module contributes a
 * {@code DataSeeder} bean in its own phase (vendors, catalog, RFQs, ...). They run
 * in {@link #order()} sequence, only when {@code app.seed.enabled=true}, so a fresh
 * database can be populated with a relationally-consistent dataset (PRD 29-32).
 */
public interface DataSeeder {

    /** Lower runs first (respect FK dependencies across modules). */
    int order();

    /** Human-readable name for logging. */
    String name();

    /** Idempotent: implementations must no-op if their data already exists. */
    void seed();
}
