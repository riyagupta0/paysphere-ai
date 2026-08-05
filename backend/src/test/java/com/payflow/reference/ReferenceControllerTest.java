package com.payflow.reference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Slice test for the reference endpoints. Security filters are disabled here so we
 * exercise the controller/service directly; auth behaviour is covered by
 * {@link com.payflow.auth.AuthIntegrationTest}.
 */
@WebMvcTest(controllers = ReferenceController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ReferenceService.class)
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
