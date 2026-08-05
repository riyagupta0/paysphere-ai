package com.payflow.common.error;

/**
 * Thrown when a domain rule or state-machine transition is violated
 * (e.g. an invalid PO status change, refund exceeding captured amount).
 * Carries a stable, language-neutral {@code code} for the i18n frontend.
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
