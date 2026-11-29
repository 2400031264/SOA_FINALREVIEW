package com.gridpulse.usage;

import com.gridpulse.usage.client.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UsageControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @MockBean MeterClient meterClient;
    @MockBean AlertClient alertClient;

    @BeforeEach
    void stubs() {
        when(meterClient.getMeter(5L)).thenReturn(new MeterDto(5L, 2L, "Home", "ACTIVE"));
        when(alertClient.evaluate(any())).thenReturn(new AlertEvaluationResponse(false, 0));
    }

    private String body(long meterId, double units) {
        return "{\"meterId\":" + meterId + ",\"consumptionUnits\":" + units + "}";
    }

    @Test
    void postReadingReturns201() throws Exception {
        mvc.perform(post("/api/usage").contentType(MediaType.APPLICATION_JSON).content(body(5, 12.5)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usageId").isNumber())
                .andExpect(jsonPath("$.alertTriggered").value(false));
    }

    @Test
    void negativeConsumptionIsRejected() throws Exception {
        mvc.perform(post("/api/usage").contentType(MediaType.APPLICATION_JSON).content(body(5, -3)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportAggregatesReadings() throws Exception {
        when(meterClient.getMeter(6L)).thenReturn(new MeterDto(6L, 2L, "Shop", "ACTIVE"));
        mvc.perform(post("/api/usage").contentType(MediaType.APPLICATION_JSON).content(body(6, 10))).andExpect(status().isCreated());
        mvc.perform(post("/api/usage").contentType(MediaType.APPLICATION_JSON).content(body(6, 30))).andExpect(status().isCreated());

        mvc.perform(get("/api/usage/meter/6/report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUnits").value(40.0))
                .andExpect(jsonPath("$.averageUnits").value(20.0))
                .andExpect(jsonPath("$.peakUnits").value(30.0))
                .andExpect(jsonPath("$.readingCount").value(2));
        mvc.perform(get("/api/usage/meter/6")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }
}
