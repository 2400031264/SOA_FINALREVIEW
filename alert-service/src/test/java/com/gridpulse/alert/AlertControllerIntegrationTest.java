package com.gridpulse.alert;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gridpulse.alert.client.MeterClient;
import com.gridpulse.alert.client.MeterDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AlertControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @MockBean MeterClient meterClient;

    @BeforeEach
    void stubs() {
        when(meterClient.getMeter(1L)).thenReturn(new MeterDto(1L, 2L, "Home", "ACTIVE"));
    }

    @Test
    void createRuleThenBreachItThroughEvaluate() throws Exception {
        String res = mvc.perform(post("/api/alerts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"thresholdValue\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertStatus").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();
        long id = om.readTree(res).get("alertId").asLong();

        mvc.perform(post("/api/alerts/evaluate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"consumptionUnits\":250}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breached").value(true));

        mvc.perform(get("/api/alerts/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertStatus").value("TRIGGERED"))
                .andExpect(jsonPath("$.triggeredValue").value(250.0));
    }

    @Test
    void invalidThresholdRejected() throws Exception {
        mvc.perform(post("/api/alerts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"thresholdValue\":-5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownAlertReturns404() throws Exception {
        mvc.perform(get("/api/alerts/999999")).andExpect(status().isNotFound());
    }

    @Test
    void userCannotListAllAlerts() throws Exception {
        mvc.perform(get("/api/alerts").header("X-User-Role", "USER").header("X-User-Id", "2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void userSeesAlertsOfOwnMeterOnly() throws Exception {
        mvc.perform(get("/api/alerts/meter/1").header("X-User-Role", "USER").header("X-User-Id", "2"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/alerts/meter/1").header("X-User-Role", "USER").header("X-User-Id", "3"))
                .andExpect(status().isForbidden());
    }
}
