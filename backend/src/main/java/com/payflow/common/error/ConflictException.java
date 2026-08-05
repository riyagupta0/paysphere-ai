package com.payflow.common.error;

/** Thrown on a state/uniqueness conflict (e.g. duplicate business key). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
