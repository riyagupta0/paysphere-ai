package com.payflow.vendor.domain;

/** Vendor lifecycle: PENDING -> APPROVED/REJECTED; APPROVED -> SUSPENDED. */
public enum VendorStatus {
    PENDING,
    APPROVED,
    REJECTED,
    SUSPENDED
}
