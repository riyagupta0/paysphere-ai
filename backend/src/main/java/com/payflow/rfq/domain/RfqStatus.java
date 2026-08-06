package com.payflow.rfq.domain;

/** DRAFT -> PUBLISHED -> AWARDED/CLOSED ; DRAFT/PUBLISHED -> CANCELLED. */
public enum RfqStatus {
    DRAFT,
    PUBLISHED,
    CLOSED,
    AWARDED,
    CANCELLED
}
