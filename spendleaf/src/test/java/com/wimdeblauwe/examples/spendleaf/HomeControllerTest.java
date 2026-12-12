package com.wimdeblauwe.examples.spendleaf;

import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;

import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest(HomeController.class)
class HomeControllerTest {

    @Autowired
    private WebClient webClient;

    @BeforeEach
    void setUp() {
        webClient.getOptions().setCssEnabled(false);
        webClient.getOptions().setJavaScriptEnabled(false);
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeDoesNotSeeTheManageMenu() throws Exception {
        HtmlPage page = webClient.getPage("/");

        assertThat(page.getElementById("nav-main")).isNotNull();
        assertThat(page.getElementById("nav-manage")).isNull();
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE", "MANAGER"})
    void managerSeesTheManageMenu() throws Exception {
        HtmlPage page = webClient.getPage("/");

        assertThat(page.getElementById("nav-main")).isNotNull();
        assertThat(page.getElementById("nav-manage")).isNotNull();
    }
}
