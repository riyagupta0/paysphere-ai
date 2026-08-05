package com.payflow.reference;

import com.payflow.reference.dto.CurrencyDto;
import com.payflow.reference.dto.LanguageDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public reference data endpoints (no authentication required). */
@RestController
@RequestMapping("${app.api.base-path}/reference")
@Tag(name = "Reference", description = "Platform reference data (languages, currencies)")
public class ReferenceController {

    private final ReferenceService referenceService;

    public ReferenceController(ReferenceService referenceService) {
        this.referenceService = referenceService;
    }

    @GetMapping("/languages")
    @Operation(summary = "List supported UI languages")
    public List<LanguageDto> languages() {
        return referenceService.languages();
    }

    @GetMapping("/currencies")
    @Operation(summary = "List supported currencies")
    public List<CurrencyDto> currencies() {
        return referenceService.currencies();
    }
}
