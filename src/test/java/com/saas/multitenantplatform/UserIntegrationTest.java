package com.saas.multitenantplatform;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saas.multitenantplatform.BaseIntegrationTest;
import com.saas.multitenantplatform.auth.dto.LoginRequest;
import com.saas.multitenantplatform.auth.dto.RegisterTenantRequest;
import com.saas.multitenantplatform.user.dto.InviteUserRequest;
import com.saas.multitenantplatform.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;

    // Use UUID so slug is always unique and short enough
    private final String uniqueId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    private final String slug = "ut" + uniqueId;
    private final String email = "admin@" + uniqueId + ".com";

    @BeforeEach
    void setUp() throws Exception {
        RegisterTenantRequest register = new RegisterTenantRequest();
        register.setCompanyName("User Test Corp");
        register.setSlug(slug);
        register.setFirstName("Admin");
        register.setLastName("User");
        register.setEmail(email);
        register.setPassword("Password@123");

        Thread.sleep(1100); // ensure unique JWT timestamp

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isOk())
                .andReturn();

        adminToken = objectMapper.readTree(
                        result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void shouldListUsersInTenant() throws Exception {
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].role").value("SUPER_ADMIN"));
    }

    @Test
    void shouldInviteNewMember() throws Exception {
        InviteUserRequest invite = new InviteUserRequest();
        invite.setEmail("member@" + uniqueId + ".com");
        invite.setFirstName("Test");
        invite.setLastName("Member");
        invite.setRole(User.Role.MEMBER);
        invite.setPassword("Password@123");

        mockMvc.perform(post("/api/users/invite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(invite)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldEnforcePlanUserLimit() throws Exception {
        for (int i = 1; i <= 2; i++) {
            Thread.sleep(1100);
            InviteUserRequest invite = new InviteUserRequest();
            invite.setEmail("user" + i + "@" + uniqueId + ".com");
            invite.setFirstName("User" + i);
            invite.setLastName("Test");
            invite.setRole(User.Role.MEMBER);
            invite.setPassword("Password@123");

            mockMvc.perform(post("/api/users/invite")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + adminToken)
                            .content(objectMapper.writeValueAsString(invite)))
                    .andExpect(status().isOk());
        }

        Thread.sleep(1100);
        InviteUserRequest blocked = new InviteUserRequest();
        blocked.setEmail("blocked@" + uniqueId + ".com");
        blocked.setFirstName("Blocked");
        blocked.setLastName("User");
        blocked.setRole(User.Role.MEMBER);
        blocked.setPassword("Password@123");

        mockMvc.perform(post("/api/users/invite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(blocked)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("User limit reached")));
    }

    @Test
    void shouldRejectUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden());
    }
}