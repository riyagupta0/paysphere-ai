package com.payflow.procurement.domain;

/** DRAFT -> SUBMITTED -> APPROVED/REJECTED ; DRAFT/SUBMITTED -> CANCELLED. */
public enum PurchaseRequestStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    REJECTED,
    CANCELLED
}
