
package com.smartinvest.chatBot.investment.controller;

import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class InvestmentOpportunityControllerTest {

    private static final String BASE_URL =
            "/api/v1/investments";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturnAllInvestments() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value("OPP-101"))
                .andExpect(jsonPath("$[1].id").value("OPP-102"))
                .andExpect(jsonPath("$[2].id").value("OPP-103"));
    }

    @Test
    void shouldReturnInvestmentDetails() throws Exception {

        mockMvc.perform(get(BASE_URL + "/OPP-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("OPP-101"))
                .andExpect(jsonPath("$.unitPrice").value(25000))
                .andExpect(jsonPath("$.unitsLeft").value(40))
                .andExpect(jsonPath("$.risk").value("Low"))
                .andExpect(jsonPath("$.expectedReturnPercent")
                        .value("9-11"));
    }

    @Test
    void shouldFilterInvestments() throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .param("risk", "Low")
                        .param("availableOnly", "true")
                        .param("maxLockInMonths", "24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("OPP-101"));
    }

    @Test
    void shouldReturnEmptyListWhenNoMatchExists()
            throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .param("maxLockInMonths", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturn404ForUnknownInvestment()
            throws Exception {

        mockMvc.perform(get(BASE_URL + "/OPP-999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        "application/problem+json"))
                .andExpect(jsonPath("$.code")
                        .value("INVESTMENT_NOT_FOUND"));
    }

    @Test
    void shouldRejectInvalidRisk() throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .param("risk", "Extreme"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0]")
                        .value("Risk must be Low, Medium or High"));
    }

    @Test
    void shouldRejectNegativeLockIn() throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .param("maxLockInMonths", "-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0]")
                        .value("Lock-in months cannot be negative"));
    }

    @Test
    void shouldRejectInvalidParameterType()
            throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .param("maxLockInMonths", "abc"))
                .andExpect(status().isBadRequest());
    }
}
