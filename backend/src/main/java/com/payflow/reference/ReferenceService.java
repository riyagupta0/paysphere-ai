package com.payflow.reference;

import com.payflow.reference.dto.CurrencyDto;
import com.payflow.reference.dto.LanguageDto;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Serves platform reference data consumed by the frontend (supported languages,
 * currencies). Static for now; later phases can source org-configurable values.
 */
@Service
public class ReferenceService {

    private static final List<LanguageDto> LANGUAGES = List.of(
            new LanguageDto("en", "English", "English"),
            new LanguageDto("hi", "Hindi", "हिन्दी"));

    private static final List<CurrencyDto> CURRENCIES = List.of(
            new CurrencyDto("INR", "₹", "Indian Rupee"));

    public List<LanguageDto> languages() {
        return LANGUAGES;
    }

    public List<CurrencyDto> currencies() {
        return CURRENCIES;
    }
}
