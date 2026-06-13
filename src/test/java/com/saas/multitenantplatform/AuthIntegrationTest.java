package com.saas.multitenantplatform;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saas.multitenantplatform.auth.dto.LoginRequest;
import com.saas.multitenantplatform.auth.dto.RegisterTenantRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldRegisterNewTenantSuccessfully() throws Exception {
        RegisterTenantRequest request = new RegisterTenantRequest();
        request.setCompanyName("Test Corp");
        request.setSlug("testcorp");
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("john@testcorp.com");
        request.setPassword("Password@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.tenantSlug").value("testcorp"));
    }

    @Test
    void shouldLoginSuccessfully() throws Exception {
        RegisterTenantRequest register = new RegisterTenantRequest();
        register.setCompanyName("Login Corp");
        register.setSlug("logincorp2");
        register.setFirstName("Jane");
        register.setLastName("Smith");
        register.setEmail("jane@logincorp2.com");
        register.setPassword("Password@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isOk());

        // Small delay to ensure different JWT timestamp
        Thread.sleep(1100);

        LoginRequest login = new LoginRequest();
        login.setSlug("logincorp2");
        login.setEmail("jane@logincorp2.com");
        login.setPassword("Password@123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.email").value("jane@logincorp2.com"))
                .andExpect(jsonPath("$.tenantSlug").value("logincorp2"));
    }

    @Test
    void shouldRejectDuplicateSlug() throws Exception {
        RegisterTenantRequest request = new RegisterTenantRequest();
        request.setCompanyName("Dup Corp");
        request.setSlug("dupcorp");
        request.setFirstName("A");
        request.setLastName("B");
        request.setEmail("a@dupcorp.com");
        request.setPassword("Password@123");

        // Register once
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        // Register again with same slug - should fail
        request.setEmail("b@dupcorp.com");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Slug 'dupcorp' is already taken"));
    }

    @Test
    void shouldRejectLoginWithWrongPassword() throws Exception {
        RegisterTenantRequest register = new RegisterTenantRequest();
        register.setCompanyName("Wrong Pass Corp");
        register.setSlug("wrongpass");
        register.setFirstName("X");
        register.setLastName("Y");
        register.setEmail("x@wrongpass.com");
        register.setPassword("Password@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isOk());

        LoginRequest login = new LoginRequest();
        login.setSlug("wrongpass");
        login.setEmail("x@wrongpass.com");
        login.setPassword("WrongPassword@999");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }
}