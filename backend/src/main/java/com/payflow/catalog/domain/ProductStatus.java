package com.payflow.catalog.domain;

/** Product lifecycle: DRAFT -> PENDING_APPROVAL -> APPROVED/REJECTED (CAT-001). */
public enum ProductStatus {
    DRAFT,
    PENDING_APPROVAL,
    APPROVED,
    REJECTED
}
