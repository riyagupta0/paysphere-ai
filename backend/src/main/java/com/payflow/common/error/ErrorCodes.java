package com.payflow.common.error;

/**
 * Stable, language-neutral error codes shared with the frontend i18n layer.
 * Extended per module in later phases (e.g. PAYMENT_FAILED, TENANT_FORBIDDEN).
 */
public final class ErrorCodes {

    private ErrorCodes() {}

    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String FORBIDDEN = "FORBIDDEN";
    public static final String CONFLICT = "CONFLICT";
    public static final String BUSINESS_RULE = "BUSINESS_RULE";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";
}
