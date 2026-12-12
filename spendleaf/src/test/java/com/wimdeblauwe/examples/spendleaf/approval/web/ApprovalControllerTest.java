package com.wimdeblauwe.examples.spendleaf.approval.web;

import com.wimdeblauwe.examples.spendleaf.infrastructure.security.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ApprovalController.class)
@Import(SecurityConfiguration.class)
class ApprovalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeIsNotAllowedToSeeApprovals() throws Exception {
        mockMvc.perform(get("/approvals"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE", "MANAGER"})
    void managerSeesApprovals() throws Exception {
        mockMvc.perform(get("/approvals"))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/index"));
    }
}
