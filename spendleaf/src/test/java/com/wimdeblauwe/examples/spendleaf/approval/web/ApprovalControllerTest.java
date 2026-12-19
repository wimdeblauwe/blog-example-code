package com.wimdeblauwe.examples.spendleaf.approval.web;

import com.wimdeblauwe.examples.spendleaf.expense.Amount;
import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseCategory;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.RejectionReason;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.ApproveExpenses;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.GetExpensesToApprove;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.RejectExpenses;
import com.wimdeblauwe.examples.spendleaf.infrastructure.security.SecurityConfiguration;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.Project;
import com.wimdeblauwe.examples.spendleaf.project.ProjectId;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.ProjectRepository;
import com.wimdeblauwe.examples.spendleaf.project.usecase.GetProjects;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.InMemoryReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.CountReceipts;
import io.github.wimdeblauwe.shadleaf.toast.Toast;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlCheckBoxInput;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlTable;
import org.htmlunit.html.HtmlTableRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasProperty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ApprovalController.class)
@Import(SecurityConfiguration.class)
@WithMockUser(username = "carol", roles = {"EMPLOYEE", "MANAGER"})
class ApprovalControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private WebClient webClient;
    @Autowired
    private ExpenseRepository repository;
    @Autowired
    private ProjectRepository projectRepository;
    @Autowired
    private InMemoryReceiptRepository receiptRepository;

    @BeforeEach
    void setUp() {
        // The in-memory repositories are shared by all tests of this class
        repository.deleteAll();
        projectRepository.deleteAll();
        receiptRepository.deleteAll();
        webClient.getOptions().setCssEnabled(false);
        webClient.getOptions().setJavaScriptEnabled(false);
    }

    @Test
    @WithMockUser(username = "alice", roles = "EMPLOYEE")
    void employeeIsNotAllowedToSeeApprovals() throws Exception {
        mockMvc.perform(get("/approvals"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice", roles = "EMPLOYEE")
    void employeeIsNotAllowedToApprove() throws Exception {
        ExpenseId id = saveSubmitted(BOB, "Taxi");

        mockMvc.perform(post("/approvals").with(csrf())
                                .param("ids", id.asString())
                                .param("decision", "approve"))
                .andExpect(status().isForbidden());

        assertThat(repository.getById(id).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testIndex() throws Exception {
        ProjectId atlas = projectRepository.nextId();
        projectRepository.save(new Project(atlas, "Atlas"));
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id)
                                .owner(ALICE)
                                .description("Hotel Ghent, 2 nights")
                                .date(LocalDate.of(2026, 11, 10))
                                .category(ExpenseCategory.TRAVEL)
                                .project(atlas)
                                .amount(Amount.ofEuros("238"))
                                .status(ExpenseStatus.SUBMITTED)
                                .build());

        mockMvc.perform(get("/approvals"))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/index"))
                .andExpect(model().attribute("pageUrl", "/approvals"));

        HtmlPage page = webClient.getPage("/approvals");
        HtmlTable table = page.getHtmlElementById("approvals-table");
        HtmlTableRow row = table.getRow(1);
        HtmlCheckBoxInput checkbox = row.getCell(0).getFirstByXPath(".//input[@type='checkbox']");
        assertThat(checkbox.getNameAttribute()).isEqualTo("ids");
        assertThat(checkbox.getValueAttribute()).isEqualTo(id.asString());
        // The checkbox is named after the description of its row
        assertThat(checkbox.getAttribute("aria-labelledby")).isEqualTo(row.getCell(1).getId());
        assertThat(row.getCell(1).asNormalizedText()).isEqualTo("Hotel Ghent, 2 nights");
        assertThat(row.getCell(2).asNormalizedText()).isEqualTo("alice");
        assertThat(row.getCell(3).asNormalizedText()).isEqualTo("10 Nov 2026");
        assertThat(row.getCell(4).asNormalizedText()).isEqualTo("Travel");
        assertThat(row.getCell(5).asNormalizedText()).isEqualTo("Atlas");
        assertThat(row.getCell(6).asNormalizedText()).isEqualTo("€238.00");
        assertThat(page.getElementById("nothing-to-approve")).isNull();
    }

    @Test
    void testIndex_receipts() throws Exception {
        ExpenseId withReceipts = saveSubmitted(ALICE, "Hotel Ghent, 2 nights");
        ExpenseId withoutReceipts = saveSubmitted(BOB, "Taxi");
        receiptRepository.save(receipt(withReceipts, "hotel-ghent.pdf"));
        receiptRepository.save(receipt(withReceipts, "parking.pdf"));

        HtmlPage page = webClient.getPage("/approvals");

        HtmlElement button = page.getHtmlElementById("approval-" + withReceipts.asString() + "-receipts");
        assertThat(button.asNormalizedText()).isEqualTo("2");
        assertThat(button.getAttribute("aria-label")).isEqualTo("Receipts of Hotel Ghent, 2 nights");
        assertThat(button.getAttribute("hx-get")).isEqualTo("/expenses/" + withReceipts.asString() + "/receipts");
        assertThat(button.getAttribute("hx-target")).isEqualTo("#expense-receipts-body");
        // Without receipts, the row has no paperclip
        assertThat(page.getElementById("approval-" + withoutReceipts.asString() + "-receipts")).isNull();
    }

    @Test
    void testIndex_onlySubmittedExpensesOfOthers() throws Exception {
        saveSubmitted(ALICE, "Hotel of Alice");
        saveSubmitted(BOB, "Taxi of Bob");
        saveSubmitted(CAROL, "Lunch of Carol");
        repository.save(expense().id(repository.nextId()).owner(ALICE).description("Draft of Alice").build());

        HtmlPage page = webClient.getPage("/approvals");

        assertThat(descriptions(page)).containsExactlyInAnyOrder("Hotel of Alice", "Taxi of Bob");
    }

    @Test
    void testIndex_nothingToApprove() throws Exception {
        saveSubmitted(CAROL, "Lunch of Carol");

        HtmlPage page = webClient.getPage("/approvals");

        assertThat(page.getElementById("nothing-to-approve")).isNotNull();
        assertThat(page.getElementById("approvals-table")).isNull();
        assertThat(page.getElementById("approvals-approve")).isNull();
    }

    @Test
    void testApprove() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");
        ExpenseId taxi = saveSubmitted(BOB, "Taxi");
        ExpenseId lunch = saveSubmitted(BOB, "Lunch");

        MockHttpServletResponse response = mockMvc.perform(post("/approvals").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .param("ids", hotel.asString(), taxi.asString())
                                                                   .param("decision", "approve"))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/index :: results"))
                .andExpect(model().attribute("page", hasProperty("totalElements", equalTo(1L))))
                .andReturn().getResponse();

        assertThat(response.getHeader("HX-Trigger")).contains("\"sl-toast\"", "2 expenses approved");
        assertThat(response.getContentAsString().strip()).startsWith("<div id=\"approvals-results\"");
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.APPROVED);
        assertThat(repository.getById(taxi).getStatus()).isEqualTo(ExpenseStatus.APPROVED);
        assertThat(repository.getById(lunch).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testIndex_rowMenu() throws Exception {
        ExpenseId id = saveSubmitted(ALICE, "Hotel");

        HtmlPage page = webClient.getPage("/approvals");

        HtmlElement menu = page.getHtmlElementById("approval-%s-actions".formatted(id.asString()));
        assertThat(menu.getElementsByTagName("button"))
                .extracting(DomNode::asNormalizedText,
                            element -> element.getAttribute("type"),
                            element -> element.getAttribute("name"),
                            element -> element.getAttribute("value"),
                            element -> element.getAttribute("hx-post"),
                            element -> element.getAttribute("hx-get"))
                .contains(tuple("Approve", "submit", "approve", id.asString(), "/approvals", ""),
                          tuple("Reject…", "button", "", "", "",
                                "/approvals/reject?ids=" + id.asString() + "&fromRowMenu=true"));
    }

    @Test
    void testApproveFromTheRowMenu() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel", LocalDate.of(2026, 11, 10));
        ExpenseId taxi = saveSubmitted(BOB, "Taxi", LocalDate.of(2026, 11, 11));
        ExpenseId lunch = saveSubmitted(BOB, "Lunch", LocalDate.of(2026, 11, 12));

        MockHttpServletResponse response = mockMvc.perform(post("/approvals").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .param("ids", lunch.asString()) // a checked row is not approved
                                                                   .param("approve", taxi.asString()))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/index :: results"))
                .andExpect(model().attribute("focusExpense", lunch))
                .andReturn().getResponse();

        assertThat(response.getHeader("HX-Trigger")).contains("\"sl-toast\"", "Expense approved", "Taxi");
        assertThat(response.getContentAsString())
                .contains("aria-label=\"Actions for Lunch\" autofocus=\"autofocus\"")
                .containsOnlyOnce(" autofocus=");
        assertThat(repository.getById(taxi).getStatus()).isEqualTo(ExpenseStatus.APPROVED);
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
        assertThat(repository.getById(lunch).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testRejectForm() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");
        ExpenseId taxi = saveSubmitted(BOB, "Taxi");

        String html = mockMvc.perform(get("/approvals/reject")
                                              .header("HX-Request", "true")
                                              .header("HX-Current-URL", "http://localhost/approvals?page=1&size=10")
                                              .param("ids", hotel.asString(), taxi.asString()))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/fragments :: reject-form"))
                .andExpect(model().attribute("pageUrl", "/approvals?page=1&size=10"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html)
                .contains("hx-post=\"/approvals?page=1&amp;size=10\"")
                .contains("name=\"ids\" value=\"" + hotel.asString() + "\"")
                .contains("name=\"ids\" value=\"" + taxi.asString() + "\"")
                .contains("Rejects 2 expenses with the same reason.");
    }

    @Test
    void testRejectForm_nothingSelected() throws Exception {
        String html = mockMvc.perform(get("/approvals/reject").header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html)
                .contains("Select the expenses you want to reject first.")
                .doesNotContain("<textarea");
    }

    @Test
    void testReject() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel", LocalDate.of(2026, 11, 10));
        ExpenseId taxi = saveSubmitted(BOB, "Taxi", LocalDate.of(2026, 11, 11));

        MockHttpServletResponse response = mockMvc.perform(post("/approvals").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .param("decision", "reject")
                                                                   .param("ids", hotel.asString())
                                                                   .param("reason", "  The receipt is missing  ")
                                                                   .param("fromRowMenu", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/index :: results"))
                .andExpect(header().string("HX-Retarget", "#approvals-results"))
                .andExpect(header().string("HX-Reswap", "outerHTML"))
                .andExpect(model().attribute("focusExpense", taxi))
                .andReturn().getResponse();

        String trigger = response.getHeader("HX-Trigger");
        assertThat(trigger).contains("\"sl-dialog-close\"", "\"sl-toast\"", "Expense rejected", "Hotel");
        assertThat(trigger.indexOf("sl-dialog-close")).isLessThan(trigger.indexOf("sl-toast"));
        Expense expense = repository.getById(hotel);
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.REJECTED);
        assertThat(expense.getRejectionReason()).isEqualTo(new RejectionReason("The receipt is missing"));
        assertThat(repository.getById(taxi).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testReject_severalExpenses() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");
        ExpenseId taxi = saveSubmitted(BOB, "Taxi");

        MockHttpServletResponse response = mockMvc.perform(post("/approvals").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .param("decision", "reject")
                                                                   .param("ids", hotel.asString(), taxi.asString())
                                                                   .param("reason", "Not a project expense"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("focusExpense", (Object) null))
                .andReturn().getResponse();

        assertThat(response.getHeader("HX-Trigger")).contains("2 expenses rejected");
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.REJECTED);
        assertThat(repository.getById(taxi).getStatus()).isEqualTo(ExpenseStatus.REJECTED);
    }

    @Test
    void testReject_oneSelectedExpense() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");
        saveSubmitted(BOB, "Taxi");

        // With Reject selected, the dialog gives the focus back to that button: no row gets it
        mockMvc.perform(post("/approvals").with(csrf())
                                .header("HX-Request", "true")
                                .param("decision", "reject")
                                .param("ids", hotel.asString())
                                .param("reason", "Not a project expense")
                                .param("fromRowMenu", "false"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("focusExpense", (Object) null));
    }

    @Test
    void testReject_withoutReason() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");

        mockMvc.perform(post("/approvals").with(csrf())
                                .header("HX-Request", "true")
                                .param("decision", "reject")
                                .param("ids", hotel.asString())
                                .param("reason", "   "))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/fragments :: reject-form"))
                .andExpect(model().attributeHasFieldErrors("rejection", "reason"))
                .andExpect(header().doesNotExist("HX-Trigger"))
                .andExpect(header().doesNotExist("HX-Retarget"));

        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testApprove_withoutJavaScript() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");
        saveSubmitted(BOB, "Taxi");

        HtmlPage page = webClient.getPage("/approvals?size=10");
        HtmlForm form = page.getHtmlElementById("approvals-form");
        HtmlCheckBoxInput checkbox = form.getFirstByXPath(".//input[@value='%s']".formatted(hotel.asString()));
        checkbox.setChecked(true);
        HtmlElement approve = page.getHtmlElementById("approvals-approve");
        HtmlPage result = approve.click();

        assertThat(result.getUrl().toString()).endsWith("/approvals?size=10");
        assertThat(descriptions(result)).containsExactly("Taxi");
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.APPROVED);
    }

    @Test
    void testApprove_withoutJavaScriptRedirects() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");

        mockMvc.perform(post("/approvals?page=0&size=10").with(csrf())
                                .param("ids", hotel.asString())
                                .param("decision", "approve"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/approvals?page=0&size=10"))
                .andExpect(flash().attribute("toasts", List.of(Toast.success("1 expense approved"))));
    }

    @Test
    void testApprove_nothingSelected() throws Exception {
        ExpenseId hotel = saveSubmitted(ALICE, "Hotel");

        MockHttpServletResponse response = mockMvc.perform(post("/approvals").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .param("decision", "approve"))
                .andExpect(status().isOk())
                .andExpect(view().name("approvals/index :: results"))
                .andReturn().getResponse();

        assertThat(response.getHeader("HX-Trigger")).contains("\"sl-toast\"", "Select the expenses first");
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testApprove_ownExpense() throws Exception {
        ExpenseId lunch = saveSubmitted(CAROL, "Lunch");

        mockMvc.perform(post("/approvals").with(csrf())
                                .header("HX-Request", "true")
                                .param("ids", lunch.asString())
                                .param("decision", "approve"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testApprove_lastExpenseOnTheLastPage() throws Exception {
        saveSubmitted(ALICE, "Hotel", LocalDate.of(2026, 11, 10));
        ExpenseId taxi = saveSubmitted(BOB, "Taxi", LocalDate.of(2026, 11, 11));

        MockHttpServletResponse response = mockMvc.perform(post("/approvals?page=1&size=1").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .param("ids", taxi.asString())
                                                                   .param("decision", "approve"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("page", hasProperty("number", equalTo(0))))
                .andExpect(model().attribute("pageUrl", "/approvals?size=1&page=0"))
                .andExpect(header().string("HX-Replace-Url", "/approvals?size=1&page=0"))
                .andReturn().getResponse();

        // The links of the answer don't repeat the posted form. Only the Reject… items in the row menus have ids.
        String html = response.getContentAsString();
        assertThat(html).doesNotContain("decision=");
        assertThat(html.split("ids=", -1).length).isEqualTo(html.split("/approvals/reject\\?ids=", -1).length);
    }

    private ExpenseId saveSubmitted(Username owner, String description) {
        return saveSubmitted(owner, description, LocalDate.of(2026, 11, 10));
    }

    private ExpenseId saveSubmitted(Username owner, String description, LocalDate date) {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id)
                                .owner(owner)
                                .description(description)
                                .date(date)
                                .status(ExpenseStatus.SUBMITTED)
                                .build());
        return id;
    }

    private static List<String> descriptions(HtmlPage page) {
        HtmlTable table = page.getHtmlElementById("approvals-table");
        return table.getBodies().getFirst().getRows().stream()
                .map(row -> row.getCell(1).asNormalizedText())
                .toList();
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        ProjectRepository projectRepository() {
            return new InMemoryProjectRepository();
        }

        @Bean
        ExpenseRepository expenseRepository(ProjectRepository projectRepository) {
            return new InMemoryExpenseRepository(projectRepository);
        }

        @Bean
        GetExpensesToApprove getExpensesToApprove(ExpenseRepository expenseRepository) {
            return new GetExpensesToApprove(expenseRepository);
        }

        @Bean
        ApproveExpenses approveExpenses(ExpenseRepository expenseRepository) {
            return new ApproveExpenses(expenseRepository);
        }

        @Bean
        RejectExpenses rejectExpenses(ExpenseRepository expenseRepository) {
            return new RejectExpenses(expenseRepository);
        }

        @Bean
        GetProjects getProjects(ProjectRepository projectRepository) {
            return new GetProjects(projectRepository);
        }

        @Bean
        InMemoryReceiptRepository receiptRepository() {
            return new InMemoryReceiptRepository();
        }

        @Bean
        CountReceipts countReceipts(InMemoryReceiptRepository receiptRepository) {
            return new CountReceipts(receiptRepository);
        }
    }
}
