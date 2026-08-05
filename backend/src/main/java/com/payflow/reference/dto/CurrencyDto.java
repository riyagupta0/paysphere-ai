package com.payflow.reference.dto;

/** A supported currency. INR is the initial default (PRD 11 / 22). */
public record CurrencyDto(String code, String symbol, String label) {}
