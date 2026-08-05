package com.payflow.reference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.payflow.common.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Slice test for the reference endpoints. Imports the (permissive Phase-0)
 * SecurityConfig so the filter chain matches runtime.
 */
@WebMvcTest(ReferenceController.class)
@Import({ReferenceService.class, SecurityConfig.class})
class ReferenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsSupportedLanguagesIncludingEnglishAndHindi() throws Exception {
        mockMvc.perform(get("/api/v1/reference/languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'en')]").exists())
                .andExpect(jsonPath("$[?(@.code == 'hi')]").exists())
                .andExpect(jsonPath("$[?(@.code == 'hi')].nativeLabel").value("हिन्दी"));
    }

    @Test
    void returnsInrCurrency() throws Exception {
        mockMvc.perform(get("/api/v1/reference/currencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("INR"))
                .andExpect(jsonPath("$[0].symbol").value("₹"));
    }
}
