package com.gridpulse.meter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MeterControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    private long createMeter(long userId, String location) throws Exception {
        String body = "{\"userId\":" + userId + ",\"location\":\"" + location + "\",\"status\":\"ACTIVE\"}";
        String res = mvc.perform(post("/api/meters").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return om.readTree(res).get("meterId").asLong();
    }

    @Test
    void createThenFetchMeter() throws Exception {
        long id = createMeter(500, "Plant 7");
        mvc.perform(get("/api/meters/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location").value("Plant 7"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void invalidBodyReturns400() throws Exception {
        mvc.perform(post("/api/meters").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1,\"location\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownMeterReturns404() throws Exception {
        mvc.perform(get("/api/meters/987654")).andExpect(status().isNotFound());
    }

    @Test
    void statusCanBePatchedAndMeterDeleted() throws Exception {
        long id = createMeter(501, "Site X");
        mvc.perform(patch("/api/meters/" + id + "/status").param("value", "FAULTY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAULTY"));
        mvc.perform(delete("/api/meters/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/meters/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void userRoleOnlySeesOwnMeters() throws Exception {
        createMeter(777, "Mine");
        createMeter(778, "Not mine");
        mvc.perform(get("/api/meters").header("X-User-Role", "USER").header("X-User-Id", "777"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].location").value("Mine"));
    }

    @Test
    void userCannotReadSomeoneElsesMeter() throws Exception {
        long id = createMeter(900, "Private");
        mvc.perform(get("/api/meters/" + id).header("X-User-Role", "USER").header("X-User-Id", "901"))
                .andExpect(status().isForbidden());
    }
}
