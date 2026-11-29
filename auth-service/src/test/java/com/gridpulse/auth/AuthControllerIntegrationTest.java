package com.gridpulse.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    private String loginJson(String u, String p) {
        return "{\"username\":\"" + u + "\",\"password\":\"" + p + "\"}";
    }

    private String token(String u, String p) throws Exception {
        String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginJson(u, p)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return om.readTree(body).get("token").asText();
    }

    @Test
    void registerCreatesUserAndRejectsDuplicates() throws Exception {
        String body = "{\"username\":\"newuser\",\"email\":\"new@x.com\",\"password\":\"secret1\"}";
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"));
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void registerValidatesInput() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"a\",\"email\":\"bad\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsJwtForValidCredentials() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginJson("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void loginFailsForWrongPassword() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginJson("admin", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointNeedsToken() throws Exception {
        mvc.perform(get("/auth/validate")).andExpect(status().isUnauthorized());
    }

    @Test
    void validateWorksWithToken() throws Exception {
        mvc.perform(get("/auth/validate").header("Authorization", "Bearer " + token("john", "john123")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("john"));
    }

    @Test
    void userCannotListUsersButAdminCan() throws Exception {
        mvc.perform(get("/auth/users").header("Authorization", "Bearer " + token("john", "john123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/auth/users").header("Authorization", "Bearer " + token("admin", "admin123")))
                .andExpect(status().isOk());
    }
}
