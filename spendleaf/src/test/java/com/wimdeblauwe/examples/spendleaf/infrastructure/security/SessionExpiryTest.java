package com.wimdeblauwe.examples.spendleaf.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The requests a page sends after its session expired: no user, and no CSRF token on the server.
 */
@WebMvcTest(LoginController.class)
@Import(SecurityConfiguration.class)
class SessionExpiryTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void htmxRequestIsSentToThePageItWasMadeFrom() throws Exception {
        mockMvc.perform(get("/expenses")
                                .header("HX-Request", "true")
                                .header("HX-Target", "div#expenses-results")
                                .header("HX-Current-URL", "http://localhost/expenses?q=taxi&page=1"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("HX-Redirect", "/expenses?q=taxi&page=1"));
    }

    @Test
    void boostedLinkIsSentToThePageItLinksTo() throws Exception {
        mockMvc.perform(get("/approvals")
                                .header("HX-Request", "true")
                                .header("HX-Boosted", "true")
                                .header("HX-Current-URL", "http://localhost/expenses"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("HX-Redirect", "/approvals"));
    }

    @Test
    void htmxRequestIsNotTheRequestToReturnTo() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/expenses/0b3c6e46-9a7e-4f2a-a7a4-6f6f4e0c1d2e")
                                .session(session)
                                .header("HX-Request", "true")
                                .header("HX-Target", "div#expense-edit-body")
                                .header("HX-Current-URL", "http://localhost/expenses"))
                .andExpect(status().isUnauthorized());

        // After signing in, the user goes to the page, and not to the fragment of the sheet
        assertThat(session.getAttribute("SPRING_SECURITY_SAVED_REQUEST")).isNull();
    }

    @Test
    void normalRequestIsStillRedirectedToTheLoginPage() throws Exception {
        mockMvc.perform(get("/expenses"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void htmxPostWithoutCsrfTokenIsSentToThePageItWasMadeFrom() throws Exception {
        // The token lived in the session that expired
        mockMvc.perform(post("/expenses/0b3c6e46-9a7e-4f2a-a7a4-6f6f4e0c1d2e/submit")
                                .header("HX-Request", "true")
                                .header("HX-Current-URL", "http://localhost/expenses?page=2"))
                .andExpect(status().isForbidden())
                .andExpect(header().string("HX-Redirect", "/expenses?page=2"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "EMPLOYEE")
    void htmxPostWithWrongCsrfTokenIsStillForbidden() throws Exception {
        mockMvc.perform(post("/expenses/0b3c6e46-9a7e-4f2a-a7a4-6f6f4e0c1d2e/submit").with(csrf().useInvalidToken())
                                .header("HX-Request", "true")
                                .header("HX-Current-URL", "http://localhost/expenses"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("HX-Redirect"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "EMPLOYEE")
    void employeeIsStillDeniedTheApprovals() throws Exception {
        mockMvc.perform(get("/approvals")
                                .header("HX-Request", "true")
                                .header("HX-Boosted", "true")
                                .header("HX-Current-URL", "http://localhost/expenses"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("HX-Redirect"));
    }
}
