package com.payflow.order.domain;

/**
 * DRAFT -> SUBMITTED -> APPROVED -> SENT -> ACKNOWLEDGED -> PARTIALLY_RECEIVED -> COMPLETED
 * DRAFT/SUBMITTED -> CANCELLED ; SENT -> REJECTED (vendor rejection).
 */
public enum PurchaseOrderStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    SENT,
    ACKNOWLEDGED,
    PARTIALLY_RECEIVED,
    COMPLETED,
    CANCELLED,
    REJECTED
}
