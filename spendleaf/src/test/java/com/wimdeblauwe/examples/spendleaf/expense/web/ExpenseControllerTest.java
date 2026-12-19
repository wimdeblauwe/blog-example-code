package com.wimdeblauwe.examples.spendleaf.expense.web;

import com.wimdeblauwe.examples.spendleaf.expense.Amount;
import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseCategory;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.CreateExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.DeleteExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.EditExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.GetExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.GetExpenses;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.SubmitExpense;
import com.wimdeblauwe.examples.spendleaf.project.Project;
import com.wimdeblauwe.examples.spendleaf.project.ProjectId;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.ProjectRepository;
import com.wimdeblauwe.examples.spendleaf.project.usecase.GetProjects;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.FileSizes;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.InMemoryReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.ReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.InMemoryReceiptStorage;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.ReceiptStorage;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.GetReceipts;
import io.github.wimdeblauwe.shadleaf.toast.Toast;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlElement;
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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionOperations;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.REASON;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.containsString;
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

@WebMvcTest(ExpenseController.class)
@Import(FileSizes.class) // used by the Receipts card on the edit page
@WithMockUser(username = "alice") // the default owner of ExpenseMother
class ExpenseControllerTest {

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
    @Autowired
    private InMemoryReceiptStorage receiptStorage;

    @BeforeEach
    void setUp() {
        // The in-memory repository is shared by all tests of this class
        repository.deleteAll();
        projectRepository.deleteAll();
        receiptRepository.deleteAll();
        receiptStorage.deleteAll();
        webClient.getOptions().setCssEnabled(false);
        webClient.getOptions().setJavaScriptEnabled(false);
    }

    @Test
    void testIndex() throws Exception {
        repository.save(expense().id(repository.nextId())
                                .description("Hotel Ghent, 2 nights")
                                .date(LocalDate.of(2026, 11, 10))
                                .category(ExpenseCategory.TRAVEL)
                                .project(null)
                                .amount(Amount.ofEuros("238"))
                                .build());

        mockMvc.perform(get("/expenses"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/index"))
                .andExpect(model().attributeExists("page"));

        HtmlPage page = webClient.getPage("/expenses");
        HtmlTable table = page.getHtmlElementById("expenses-table");
        HtmlTableRow row = table.getRow(1);
        assertThat(row.getCell(0).asNormalizedText()).isEqualTo("Hotel Ghent, 2 nights");
        assertThat(row.getCell(1).asNormalizedText()).isEqualTo("10 Nov 2026");
        assertThat(row.getCell(2).asNormalizedText()).isEqualTo("Travel");
        assertThat(row.getCell(3).asNormalizedText()).isEqualTo("—");
        assertThat(row.getCell(4).asNormalizedText()).isEqualTo("€238.00");
        assertThat(row.getCell(5).asNormalizedText()).isEqualTo("Draft");
        assertThat(row.getCell(5).<HtmlElement>querySelector("[data-variant]").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(page.getElementById("no-expenses")).isNull();
    }

    @Test
    void testIndex_showsProjectName() throws Exception {
        ProjectId projectId = projectRepository.nextId();
        projectRepository.save(new Project(projectId, "Atlas"));
        repository.save(expense().id(repository.nextId()).project(projectId).build());

        HtmlPage page = webClient.getPage("/expenses");

        HtmlTable table = page.getHtmlElementById("expenses-table");
        assertThat(table.getRow(1).getCell(3).asNormalizedText()).isEqualTo("Atlas");
    }

    @Test
    void testIndex_rowMenu() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Hotel Ghent, 2 nights").build());

        HtmlPage page = webClient.getPage("/expenses");

        HtmlElement trigger = page.getHtmlElementById("expense-%s-actions-trigger".formatted(id.asString()));
        assertThat(trigger.getAttribute("aria-label")).isEqualTo("Actions for Hotel Ghent, 2 nights");
        HtmlElement menu = page.getHtmlElementById("expense-%s-actions".formatted(id.asString()));
        assertThat(menu.getElementsByTagName("a"))
                .extracting(DomNode::asNormalizedText, element -> element.getAttribute("href"))
                .containsExactly(tuple("Edit", "/expenses/" + id.asString()));
        assertThat(menu.getElementsByTagName("button"))
                .extracting(DomNode::asNormalizedText,
                            element -> element.getAttribute("hx-get"),
                            element -> element.getAttribute("hx-post"),
                            element -> element.getAttribute("hx-target"))
                .containsExactly(tuple("Submit", "", "/expenses/" + id.asString() + "/submit", ""),
                                 tuple("Delete", "/expenses/" + id.asString() + "/delete", "", "#modal-root"));
        assertThat(page.getElementById("modal-root")).isNotNull();
    }

    @Test
    void testIndex_onlyExpensesOfTheSignedInUser() throws Exception {
        saveExpense("Taxi", LocalDate.of(2026, 11, 1), "10.00");
        repository.save(expense().id(repository.nextId()).owner(BOB).description("Hotel of Bob").build());

        HtmlPage page = webClient.getPage("/expenses");

        assertThat(descriptions(page)).containsExactly("Taxi");
    }

    @Test
    void testIndex_submittedExpenseCanNoLongerBeChanged() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).status(ExpenseStatus.SUBMITTED).build());

        HtmlPage page = webClient.getPage("/expenses");

        HtmlTable table = page.getHtmlElementById("expenses-table");
        assertThat(table.getRow(1).getCell(0).getElementsByTagName("a")).isEmpty();
        HtmlElement menu = page.getHtmlElementById("expense-%s-actions".formatted(id.asString()));
        assertThat(menu.getElementsByTagName("a"))
                .extracting(DomNode::asNormalizedText,
                            element -> element.getAttribute("aria-disabled"),
                            element -> element.hasAttribute("href"))
                .containsExactly(tuple("Edit", "true", false));
        assertThat(menu.getElementsByTagName("button"))
                .extracting(DomNode::asNormalizedText, element -> element.hasAttribute("disabled"))
                .containsExactly(tuple("Submit", true), tuple("Delete", true));
    }

    @Test
    void testIndex_rejectedExpenseShowsTheReason() throws Exception {
        ExpenseId id = repository.nextId();
        Expense expense = expense().id(id).description("Taxi").status(ExpenseStatus.SUBMITTED).build();
        expense.reject(CAROL, REASON);
        repository.save(expense);

        HtmlPage page = webClient.getPage("/expenses");

        // The popover's id is on its content, which the trigger opens with popovertarget
        HtmlElement trigger = page.querySelector("[popovertarget='expense-%s-rejection']".formatted(id.asString()));
        assertThat(trigger.getAttribute("aria-label")).isEqualTo("Why Taxi was rejected");
        HtmlElement content = page.getHtmlElementById("expense-%s-rejection".formatted(id.asString()));
        assertThat(content.asNormalizedText()).contains("Reason for rejection", "The receipt is missing");
    }

    @Test
    void testIndex_noReasonForOtherStatuses() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).status(ExpenseStatus.APPROVED).build());

        HtmlPage page = webClient.getPage("/expenses");

        assertThat(page.getElementById("expense-%s-rejection".formatted(id.asString()))).isNull();
    }

    @Test
    void testIndex_sortedByProjectName() throws Exception {
        ProjectId borealis = projectRepository.nextId();
        projectRepository.save(new Project(borealis, "Borealis"));
        ProjectId atlas = projectRepository.nextId();
        projectRepository.save(new Project(atlas, "Atlas"));
        repository.save(expense().id(repository.nextId()).description("Hotel").project(borealis).build());
        repository.save(expense().id(repository.nextId()).description("Lunch").project(null).build());
        repository.save(expense().id(repository.nextId()).description("Train").project(atlas).build());

        HtmlPage page = webClient.getPage("/expenses?sort=project");

        assertThat(descriptions(page)).containsExactly("Train", "Hotel", "Lunch");
    }

    @Test
    void testIndex_noExpenses() throws Exception {
        HtmlPage page = webClient.getPage("/expenses");

        assertThat(page.getElementById("no-expenses")).isNotNull();
        assertThat(page.getElementById("expenses-table")).isNull();
        assertThat(page.getElementById("expenses-search")).isNull();
    }

    @Test
    void testIndex_noMatchingExpenses() throws Exception {
        saveExpense("Taxi", LocalDate.of(2026, 11, 1), "10.00");

        HtmlPage page = webClient.getPage("/expenses?q=hotel");

        assertThat(page.getElementById("no-expenses")).isNull();
        assertThat(page.getElementById("expenses-search")).isNotNull();
        assertThat(page.getElementById("expenses-table")).isNotNull();
        assertThat(page.getElementById("no-matching-expenses").asNormalizedText())
                .contains("No expenses found")
                .contains("Clear filters");
        assertThat(page.getHtmlElementById("expenses-results").asXml()).doesNotContain("pagination");
    }

    @Test
    void testIndex_noMatchingExpensesAsFragment() throws Exception {
        saveExpense("Taxi", LocalDate.of(2026, 11, 1), "10.00");

        String html = mockMvc.perform(get("/expenses?q=hotel")
                                              .header("HX-Request", "true")
                                              .header("HX-Target", "div#expenses-results"))
                .andExpect(view().name("expenses/index :: results"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("id=\"no-matching-expenses\"")
                .doesNotContain("id=\"no-expenses\"");
    }

    @Test
    void testIndex_sortedByDateDescendingByDefault() throws Exception {
        saveExpense("Oldest", LocalDate.of(2026, 9, 1), "10.00");
        saveExpense("Newest", LocalDate.of(2026, 11, 1), "20.00");
        saveExpense("Middle", LocalDate.of(2026, 10, 1), "30.00");

        HtmlPage page = webClient.getPage("/expenses");

        assertThat(descriptions(page)).containsExactly("Newest", "Middle", "Oldest");
    }

    @Test
    void testIndex_sortedByAmount() throws Exception {
        saveExpense("Medium", LocalDate.of(2026, 9, 1), "42.50");
        saveExpense("Expensive", LocalDate.of(2026, 11, 1), "238.00");
        saveExpense("Cheap", LocalDate.of(2026, 10, 1), "18.00");

        HtmlPage page = webClient.getPage("/expenses?sort=amount,desc");

        assertThat(descriptions(page)).containsExactly("Expensive", "Medium", "Cheap");
    }

    @Test
    void testIndex_filteredByQueryParameters() throws Exception {
        repository.save(expense().id(repository.nextId()).description("Hotel Ghent")
                                .category(ExpenseCategory.TRAVEL).date(LocalDate.of(2026, 11, 10)).build());
        repository.save(expense().id(repository.nextId()).description("Hotel breakfast")
                                .category(ExpenseCategory.MEALS).date(LocalDate.of(2026, 11, 10)).build());
        repository.save(expense().id(repository.nextId()).description("Hotel Bruges")
                                .category(ExpenseCategory.TRAVEL).date(LocalDate.of(2026, 9, 1)).build());
        repository.save(expense().id(repository.nextId()).description("Train")
                                .category(ExpenseCategory.TRAVEL).date(LocalDate.of(2026, 11, 10)).build());

        HtmlPage page = webClient.getPage("/expenses?q=+hotel+&category=TRAVEL&from=2026-11-01&to=2026-11-30");

        assertThat(descriptions(page)).containsExactly("Hotel Ghent");
    }

    @Test
    void testIndex_searchFormShowsTheCurrentFilter() throws Exception {
        saveExpense("Hotel", LocalDate.of(2026, 11, 10), "100.00");

        HtmlPage page = webClient.getPage("/expenses?q=hotel&category=TRAVEL&status=DRAFT&from=2026-11-01&to=2026-11-30");

        assertThat(page.getElementById("expenses-q").getAttribute("value")).isEqualTo("hotel");
        assertThat(page.getElementById("expenses-category").asXml()).contains("value=\"TRAVEL\" selected=\"selected\"");
        assertThat(page.getElementById("expenses-status").asXml()).contains("value=\"DRAFT\" selected=\"selected\"");
        assertThat(page.getElementById("expenses-from").getAttribute("value")).isEqualTo("2026-11-01");
        assertThat(page.getElementById("expenses-to").getAttribute("value")).isEqualTo("2026-11-30");
    }

    @Test
    void testIndex_searchFormKeepsSortAndSizeButNotPage() throws Exception {
        saveExpense("Hotel", LocalDate.of(2026, 11, 10), "100.00");

        HtmlPage page = webClient.getPage("/expenses?q=hotel&sort=amount,desc&size=20&page=1");

        List<String> hidden = page.getElementById("expenses-results")
                .querySelectorAll("input[type=hidden][form=expenses-search]").stream()
                .map(node -> ((HtmlElement) node).getAttribute("name") + "="
                             + ((HtmlElement) node).getAttribute("value"))
                .toList();
        assertThat(hidden).containsExactly("sort=amount,desc", "size=20");
    }

    @Test
    void testIndex_emptyFilterParametersDoNotFilter() throws Exception {
        saveExpense("Taxi", LocalDate.of(2026, 11, 1), "10.00");

        HtmlPage page = webClient.getPage("/expenses?q=&category=&status=&from=&to=");

        assertThat(descriptions(page)).containsExactly("Taxi");
    }

    @Test
    void testIndex_invalidFilterValue() throws Exception {
        mockMvc.perform(get("/expenses?status=PAID"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testIndex_invalidSortKeepsTheFilter() throws Exception {
        mockMvc.perform(get("/expenses?q=hotel&sort=password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/expenses?q=hotel"));
    }

    @Test
    void testIndex_htmxRequestForTheResultsGetsOnlyTheResults() throws Exception {
        saveExpense("Hotel", LocalDate.of(2026, 11, 10), "100.00");

        String html = mockMvc.perform(get("/expenses?q=hotel")
                                              .header("HX-Request", "true")
                                              .header("HX-Source", "form#expenses-search")
                                              .header("HX-Target", "div#expenses-results"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/index :: results"))
                .andExpect(header().string("Vary", containsString("HX-Request")))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).startsWith("<div id=\"expenses-results\">")
                .contains("Hotel")
                .doesNotContain("<html")
                .doesNotContain("id=\"expenses-search\"");
    }

    @Test
    void testIndex_boostedLinkInTheSidebarGetsTheWholePage() throws Exception {
        mockMvc.perform(get("/expenses")
                                .header("HX-Request", "true")
                                .header("HX-Boosted", "true")
                                .header("HX-Source", "a")
                                .header("HX-Target", "body"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/index"));
    }

    @Test
    void testIndex_historyRestoreGetsTheWholePage() throws Exception {
        mockMvc.perform(get("/expenses?q=hotel")
                                .header("HX-Request", "true")
                                .header("HX-History-Restore-Request", "true")
                                .header("HX-Target", "body"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/index"));
    }

    @Test
    void testIndex_pagedBy10ByDefault() throws Exception {
        for (int i = 1; i <= 12; i++) {
            saveExpense("Expense " + i, LocalDate.of(2026, 11, i), "10.00");
        }

        assertThat(descriptions(webClient.getPage("/expenses"))).hasSize(10);
        assertThat(descriptions(webClient.getPage("/expenses?page=1")))
                .containsExactly("Expense 2", "Expense 1");
    }

    @Test
    void testIndex_invalidSortRedirectsWithoutSortAndPage() throws Exception {
        mockMvc.perform(get("/expenses?sort=password&size=20&page=3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/expenses?size=20"));
    }

    @Test
    void testIndex_invalidSortWithValidSortRedirects() throws Exception {
        mockMvc.perform(get("/expenses?sort=amount,desc&sort=password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/expenses"));
    }

    @Test
    void testCreateExpenseForm() throws Exception {
        mockMvc.perform(get("/expenses/create"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/edit"))
                .andExpect(model().attribute("expense", hasProperty("date", equalTo(LocalDate.now()))));

        HtmlPage page = webClient.getPage("/expenses/create");
        assertThat(page.getElementById("expense-form")).isNotNull();
        assertThat(page.getElementById("description").getAttribute("name")).isEqualTo("description");
        // Receipts can only be added to an expense that exists
        assertThat(page.getElementById("receipts")).isNull();
    }

    @Test
    void testCreateExpense() throws Exception {
        ProjectId projectId = projectRepository.nextId();
        projectRepository.save(new Project(projectId, "Atlas"));

        mockMvc.perform(post("/expenses/create").with(csrf())
                                .param("description", "  Hotel Ghent, 2 nights  ")
                                .param("amount", "238.5")
                                .param("date", "2026-11-10")
                                .param("category", "TRAVEL")
                                .param("project", projectId.asString())
                                .param("billable", "true")
                                .param("notes", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses"))
                .andExpect(flash().attribute("toasts", List.of(
                        Toast.success("Expense created").withDescription("Hotel Ghent, 2 nights"))));

        Expense expense = repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10)).getContent().getFirst();
        assertThat(expense.getDescription()).isEqualTo("Hotel Ghent, 2 nights");
        assertThat(expense.getAmount()).isEqualTo(Amount.ofEuros("238.50"));
        assertThat(expense.getDate()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(expense.getCategory()).isEqualTo(ExpenseCategory.TRAVEL);
        assertThat(expense.getProject()).isEqualTo(projectId);
        assertThat(expense.isBillable()).isTrue();
        assertThat(expense.getNotes()).isNull();
    }

    @Test
    void testCreateExpense_withoutProject() throws Exception {
        mockMvc.perform(post("/expenses/create").with(csrf())
                                .param("description", "Book")
                                .param("amount", "35")
                                .param("date", "2026-11-10")
                                .param("category", "TRAINING")
                                .param("project", ""))
                .andExpect(status().is3xxRedirection());

        Expense expense = repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10)).getContent().getFirst();
        assertThat(expense.getProject()).isNull();
        assertThat(expense.isBillable()).isFalse();
    }

    @Test
    void testCreateExpense_validationErrors() throws Exception {
        mockMvc.perform(post("/expenses/create").with(csrf())
                                .param("description", "   ")
                                .param("amount", "abc")
                                .param("date", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/edit"))
                .andExpect(model().attributeHasFieldErrorCode("expense", "description", "NotBlank"))
                .andExpect(model().attributeHasFieldErrorCode("expense", "amount", "typeMismatch"))
                .andExpect(model().attributeHasFieldErrorCode("expense", "date", "PastOrPresent"))
                .andExpect(model().attributeHasFieldErrorCode("expense", "category", "NotNull"));

        assertThat(repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10)).getContent()).isEmpty();
    }

    @Test
    void testIndex_showsToastFromFlashAttribute() throws Exception {
        String html = mockMvc.perform(get("/expenses")
                                              .flashAttr("toasts", List.of(Toast.success("Expense created")
                                                                                   .withDescription("Hotel Ghent, 2 nights"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Expense created").contains("Hotel Ghent, 2 nights");
    }

    @Test
    void testCreateExpenseForm_noErrorSummary() throws Exception {
        HtmlPage page = webClient.getPage("/expenses/create");

        assertThat(page.getElementById("expense-errors")).isNull();
    }

    @Test
    void testCreateExpense_errorSummaryAndMessages() throws Exception {
        String html = mockMvc.perform(post("/expenses/create").with(csrf()).param("description", ""))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("id=\"expense-errors\"")
                .contains("Enter a description.")
                .contains("Enter an amount, like 12.50.")
                .contains("Pick the date of the expense.")
                .contains("Select a category.");
    }

    @Test
    void testEditExpenseForm() throws Exception {
        ProjectId projectId = projectRepository.nextId();
        projectRepository.save(new Project(projectId, "Atlas"));
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id)
                                .description("Hotel Ghent, 2 nights")
                                .amount(Amount.ofEuros("238.00"))
                                .date(LocalDate.of(2026, 11, 10))
                                .category(ExpenseCategory.TRAVEL)
                                .project(projectId)
                                .billable(true)
                                .build());

        HtmlPage page = webClient.getPage("/expenses/" + id.asString());

        assertThat(page.getTitleText()).isEqualTo("Edit expense - Spendleaf");
        assertThat(page.getElementById("expense-form").getAttribute("action")).isEqualTo("/expenses/" + id.asString());
        assertThat(page.getElementById("description").getAttribute("value")).isEqualTo("Hotel Ghent, 2 nights");
        assertThat(page.getElementById("amount").getAttribute("value")).isEqualTo("238.00");
        assertThat(page.getElementById("date").getAttribute("value")).isEqualTo("2026-11-10");
        assertThat(page.getElementById("billable").hasAttribute("checked")).isTrue();
        assertThat(page.getElementById("project").asXml()).contains("value=\"" + projectId.asString() + "\" selected=\"selected\"");
    }

    @Test
    void testEditExpenseForm_showsReceiptsCard() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());
        Receipt receipt = receipt(id, "hotel-ghent.pdf");
        receiptRepository.save(receipt);

        HtmlPage page = webClient.getPage("/expenses/" + id.asString());

        String receiptId = receipt.getId().asString();
        assertThat(page.getElementById("receipt-" + receiptId).asNormalizedText()).contains("hotel-ghent.pdf", "PDF · 120 KB");
        assertThat(page.getElementById("receipt-" + receiptId + "-download").getAttribute("href"))
                .isEqualTo("/receipts/" + receiptId);
        assertThat(page.getElementById("receipts-upload").getAttribute("action"))
                .isEqualTo("/expenses/" + id.asString() + "/receipts");
    }

    @Test
    void testEditExpenseForm_noReceipts() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());

        HtmlPage page = webClient.getPage("/expenses/" + id.asString());

        assertThat(page.getElementById("receipts")).isNotNull();
        assertThat(page.getElementById("receipts-list")).isNull();
    }

    @Test
    void testEditExpenseForm_unknownExpense() throws Exception {
        mockMvc.perform(get("/expenses/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void testEditExpenseForm_expenseOfSomebodyElse() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(BOB).build());

        mockMvc.perform(get("/expenses/" + id.asString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void testEditExpenseForm_submittedExpense() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).status(ExpenseStatus.SUBMITTED).build());

        mockMvc.perform(get("/expenses/" + id.asString()))
                .andExpect(status().isConflict());
    }

    @Test
    void testSubmitExpense() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").build());

        MockHttpServletResponse response = mockMvc.perform(post("/expenses/" + id.asString() + "/submit").with(csrf())
                                                                   .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/fragments :: row-oob"))
                .andExpect(header().string("HX-Reswap", "none"))
                .andReturn().getResponse();

        assertThat(response.getHeader("HX-Trigger")).contains("\"sl-toast\"", "Expense submitted", "Taxi");
        assertThat(response.getContentAsString().strip())
                .startsWith("<tr id=\"expense-" + id.asString() + "\"")
                .contains("hx-swap-oob=\"true\"")
                .contains("Submitted")
                .contains("id=\"expense-%s-actions-trigger\"".formatted(id.asString()));
        assertThat(repository.getById(id).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testSubmitExpense_expenseOfSomebodyElse() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(BOB).build());

        mockMvc.perform(post("/expenses/" + id.asString() + "/submit").with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isNotFound());
        assertThat(repository.getById(id).getStatus()).isEqualTo(ExpenseStatus.DRAFT);
    }

    @Test
    void testEditExpense() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").billable(true).build());

        mockMvc.perform(post("/expenses/" + id.asString()).with(csrf())
                                .param("description", "Taxi to the airport")
                                .param("amount", "42.5")
                                .param("date", "2026-11-12")
                                .param("category", "TRAVEL")
                                .param("_billable", "on"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses"))
                .andExpect(flash().attribute("toasts", List.of(
                        Toast.success("Expense updated").withDescription("Taxi to the airport"))));

        Expense expense = repository.getById(id);
        assertThat(expense.getDescription()).isEqualTo("Taxi to the airport");
        assertThat(expense.getAmount()).isEqualTo(Amount.ofEuros("42.50"));
        assertThat(expense.getDate()).isEqualTo(LocalDate.of(2026, 11, 12));
        assertThat(expense.isBillable()).isFalse();
    }

    @Test
    void testEditExpense_validationErrors() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").build());

        String html = mockMvc.perform(post("/expenses/" + id.asString()).with(csrf()).param("description", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/edit"))
                .andExpect(model().attributeHasFieldErrorCode("expense", "description", "NotBlank"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("action=\"/expenses/" + id.asString() + "\"");
        assertThat(repository.getById(id).getDescription()).isEqualTo("Taxi");
    }

    @Test
    void testIndex_editSheet() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());

        HtmlPage page = webClient.getPage("/expenses");

        assertThat(page.getElementById("expense-edit-body")).isNotNull();
        HtmlElement row = page.getHtmlElementById("expense-" + id.asString());
        assertThat(row.hasAttribute("hx-swap-oob")).isFalse();
        HtmlElement menu = page.getHtmlElementById("expense-%s-actions".formatted(id.asString()));
        HtmlElement edit = menu.querySelector("a[hx-get]");
        assertThat(edit.getAttribute("hx-get")).isEqualTo("/expenses/" + id.asString());
        assertThat(edit.getAttribute("hx-target")).isEqualTo("#expense-edit-body");
    }

    @Test
    void testEditExpenseForm_inTheSheet() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").build());
        receiptRepository.save(receipt(id, "taxi-ghent.pdf"));

        String html = mockMvc.perform(get("/expenses/" + id.asString())
                                              .header("HX-Request", "true")
                                              .header("HX-Target", "div#expense-edit-body"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/fragments :: sheet-content"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html.strip()).startsWith("<form id=\"expense-sheet-form\"");
        assertThat(html).contains("hx-post=\"/expenses/" + id.asString() + "\"")
                .contains("value=\"Taxi\"")
                // The receipts below the form, with an upload form of their own
                .contains("id=\"receipts\"", "taxi-ghent.pdf", "id=\"receipts-upload\"")
                .doesNotContain("<html");
    }

    @Test
    void testEditExpenseForm_boostedLinkGetsTheWholePage() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());

        mockMvc.perform(get("/expenses/" + id.asString())
                                .header("HX-Request", "true")
                                .header("HX-Boosted", "true")
                                .header("HX-Target", "body"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/edit"));
    }

    @Test
    void testEditExpense_fromTheSheet() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").build());

        MockHttpServletResponse response = mockMvc.perform(post("/expenses/" + id.asString()).with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .header("HX-Target", "form#expense-sheet-form")
                                                                   .param("description", "Taxi to the airport")
                                                                   .param("amount", "42.5")
                                                                   .param("date", "2026-11-12")
                                                                   .param("category", "TRAVEL"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/fragments :: row-oob"))
                .andExpect(header().string("HX-Reswap", "none"))
                .andExpect(flash().attributeCount(0))
                .andReturn().getResponse();

        String trigger = response.getHeader("HX-Trigger");
        assertThat(trigger).contains("\"sl-dialog-close\"", "\"sl-toast\"", "Expense updated", "Taxi to the airport");
        assertThat(trigger.indexOf("sl-dialog-close")).isLessThan(trigger.indexOf("sl-toast"));
        assertThat(response.getContentAsString().strip())
                .startsWith("<tr id=\"expense-" + id.asString() + "\"")
                .contains("hx-swap-oob=\"true\"")
                .contains("Taxi to the airport")
                .contains("id=\"expense-%s-actions-trigger\"".formatted(id.asString()));
        assertThat(repository.getById(id).getDescription()).isEqualTo("Taxi to the airport");
    }

    @Test
    void testEditExpense_fromTheSheetValidationErrors() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").build());

        String html = mockMvc.perform(post("/expenses/" + id.asString()).with(csrf())
                                              .header("HX-Request", "true")
                                              .header("HX-Target", "form#expense-sheet-form")
                                              .param("description", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/fragments :: sheet-form"))
                .andExpect(header().doesNotExist("HX-Trigger"))
                .andExpect(model().attributeHasFieldErrorCode("expense", "description", "NotBlank"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).startsWith("<form id=\"expense-sheet-form\"");
        assertThat(repository.getById(id).getDescription()).isEqualTo("Taxi");
    }

    @Test
    void testDeleteExpenseDialog() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Taxi").build());

        String html = mockMvc.perform(get("/expenses/" + id.asString() + "/delete")
                                              .header("HX-Request", "true")
                                              .header("HX-Target", "div#modal-root")
                                              .header("HX-Current-URL", "http://localhost:8080/expenses?q=taxi&sort=amount,desc&page=1"))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/fragments :: delete-dialog"))
                .andExpect(model().attribute("pageUrl", "/expenses?q=taxi&sort=amount,desc&page=1"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html.strip()).startsWith("<dialog class=\"alert-dialog\"");
        assertThat(html).contains("id=\"expense-delete\"")
                .contains("data-show-modal=\"true\"")
                .contains("Delete Taxi?")
                .contains("name=\"delete\"")
                .contains("value=\"" + id.asString() + "\"")
                .contains("hx-post=\"/expenses?q=taxi&amp;sort=amount,desc&amp;page=1\"")
                .contains("hx-target=\"#expenses-results\"");
    }

    @Test
    void testDeleteExpenseDialog_withoutCurrentUrl() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());

        mockMvc.perform(get("/expenses/" + id.asString() + "/delete")
                                .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pageUrl", "/expenses"));
    }

    @Test
    void testDeleteExpense() throws Exception {
        ExpenseId hotel = repository.nextId();
        repository.save(expense().id(hotel).description("Hotel").date(LocalDate.of(2026, 11, 12)).build());
        ExpenseId taxi = repository.nextId();
        repository.save(expense().id(taxi).description("Taxi").date(LocalDate.of(2026, 11, 11)).build());
        ExpenseId lunch = repository.nextId();
        repository.save(expense().id(lunch).description("Lunch").date(LocalDate.of(2026, 11, 10)).build());

        MockHttpServletResponse response = mockMvc.perform(post("/expenses?sort=date,desc").with(csrf())
                                                                   .header("HX-Request", "true")
                                                                   .header("HX-Target", "div#expenses-results")
                                                                   .param("delete", taxi.asString()))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/index :: results"))
                .andExpect(model().attribute("page", hasProperty("totalElements", equalTo(2L))))
                .andExpect(model().attribute("focusExpense", lunch))
                .andExpect(header().doesNotExist("HX-Replace-Url"))
                .andReturn().getResponse();

        String trigger = response.getHeader("HX-Trigger");
        assertThat(trigger).contains("\"sl-dialog-close\"", "\"sl-toast\"", "Expense deleted", "Taxi");
        assertThat(trigger.indexOf("sl-dialog-close")).isLessThan(trigger.indexOf("sl-toast"));
        assertThat(response.getContentAsString().strip()).startsWith("<div id=\"expenses-results\"");
        assertThat(response.getContentAsString())
                .contains("aria-label=\"Actions for Lunch\" autofocus=\"autofocus\"")
                .containsOnlyOnce(" autofocus=");
        assertThat(repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10)))
                .extracting(Expense::getId)
                .containsExactly(hotel, lunch);
    }

    @Test
    void testDeleteExpense_alsoDeletesItsReceipts() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).description("Hotel").build());
        Receipt receipt = receipt(id, "hotel-ghent.pdf");
        receiptRepository.save(receipt);
        receiptStorage.store(receipt.getId(), new ByteArrayResource(new byte[]{1, 2, 3}));

        mockMvc.perform(post("/expenses").with(csrf())
                                .header("HX-Request", "true")
                                .header("HX-Target", "div#expenses-results")
                                .param("delete", id.asString()))
                .andExpect(status().isOk());

        assertThat(receiptRepository.findAllByExpenseId(id)).isEmpty();
        assertThat(receiptStorage.contains(receipt.getId())).isFalse();
    }

    @Test
    void testDeleteExpense_lastRowFocusesTheRowBefore() throws Exception {
        ExpenseId hotel = repository.nextId();
        repository.save(expense().id(hotel).description("Hotel").date(LocalDate.of(2026, 11, 12)).build());
        ExpenseId taxi = repository.nextId();
        repository.save(expense().id(taxi).description("Taxi").date(LocalDate.of(2026, 11, 11)).build());

        mockMvc.perform(post("/expenses").with(csrf())
                                .header("HX-Request", "true")
                                .header("HX-Target", "div#expenses-results")
                                .param("delete", taxi.asString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("focusExpense", hotel));
    }

    @Test
    void testDeleteExpense_onlyRowOnTheLastPageShowsThePageBefore() throws Exception {
        for (int day = 1; day <= 10; day++) {
            repository.save(expense().id(repository.nextId()).date(LocalDate.of(2026, 11, 10 + day)).build());
        }
        ExpenseId oldest = repository.nextId();
        repository.save(expense().id(oldest).description("Oldest").date(LocalDate.of(2026, 11, 1)).build());

        mockMvc.perform(post("/expenses?sort=date,desc&page=1").with(csrf())
                                .header("HX-Request", "true")
                                .header("HX-Target", "div#expenses-results")
                                .param("delete", oldest.asString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("page", hasProperty("number", equalTo(0))))
                .andExpect(model().attribute("page", hasProperty("numberOfElements", equalTo(10))))
                .andExpect(header().string("HX-Replace-Url", "http://localhost/expenses?sort=date,desc&page=0"));
    }

    @Test
    void testDeleteExpense_lastExpenseRemovesTheSearchAndTheNewExpenseButton() throws Exception {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());

        String html = mockMvc.perform(post("/expenses").with(csrf())
                                              .header("HX-Request", "true")
                                              .header("HX-Target", "div#expenses-results")
                                              .param("delete", id.asString()))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/fragments :: last-expense-deleted"))
                .andExpect(model().attribute("focusExpense", (Object) null))
                .andExpect(header().string("HX-Trigger", containsString("Expense deleted")))
                .andReturn().getResponse().getContentAsString();

        assertThat(html.strip()).startsWith("<div id=\"expenses-results\"");
        assertThat(html).contains("id=\"no-expenses\"")
                .contains("<div id=\"expenses-search\" hx-swap-oob=\"delete\"></div>")
                .contains("<div id=\"new-expense\" hx-swap-oob=\"delete\"></div>")
                .containsOnlyOnce(" autofocus");
        assertThat(html.substring(html.indexOf(" autofocus") - 200, html.indexOf(" autofocus"))).contains("/expenses/create");
    }

    @Test
    void testDeleteExpense_lastMatchingExpenseKeepsTheSearch() throws Exception {
        ExpenseId taxi = repository.nextId();
        repository.save(expense().id(taxi).description("Taxi").build());
        repository.save(expense().id(repository.nextId()).description("Hotel").build());

        mockMvc.perform(post("/expenses?q=taxi").with(csrf())
                                .header("HX-Request", "true")
                                .header("HX-Target", "div#expenses-results")
                                .param("delete", taxi.asString()))
                .andExpect(status().isOk())
                .andExpect(view().name("expenses/index :: results"));
    }

    @Test
    void testIndex_newExpenseButtonInTheHeaderHasAnId() throws Exception {
        repository.save(expense().id(repository.nextId()).build());

        HtmlPage page = webClient.getPage("/expenses");

        assertThat(page.getElementById("new-expense").getAttribute("href")).isEqualTo("/expenses/create");
    }

    private void saveExpense(String description, LocalDate date, String amount) {
        repository.save(expense().id(repository.nextId())
                                .description(description)
                                .date(date)
                                .amount(Amount.ofEuros(amount))
                                .build());
    }

    private static List<String> descriptions(HtmlPage page) {
        HtmlTable table = page.getHtmlElementById("expenses-table");
        return table.getBodies().getFirst().getRows().stream()
                .map(row -> row.getCell(0).asNormalizedText())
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
        GetExpenses getExpenses(ExpenseRepository expenseRepository) {
            return new GetExpenses(expenseRepository);
        }

        @Bean
        GetExpense getExpense(ExpenseRepository expenseRepository) {
            return new GetExpense(expenseRepository);
        }

        @Bean
        CreateExpense createExpense(ExpenseRepository expenseRepository) {
            return new CreateExpense(expenseRepository);
        }

        @Bean
        EditExpense editExpense(ExpenseRepository expenseRepository) {
            return new EditExpense(expenseRepository);
        }

        @Bean
        InMemoryReceiptRepository receiptRepository() {
            return new InMemoryReceiptRepository();
        }

        @Bean
        InMemoryReceiptStorage receiptStorage() {
            return new InMemoryReceiptStorage();
        }

        @Bean
        DeleteExpense deleteExpense(ExpenseRepository expenseRepository,
                                    ReceiptRepository receiptRepository,
                                    ReceiptStorage receiptStorage) {
            return new DeleteExpense(expenseRepository, receiptRepository, receiptStorage,
                                     TransactionOperations.withoutTransaction());
        }

        @Bean
        GetReceipts getReceipts(ExpenseRepository expenseRepository, ReceiptRepository receiptRepository) {
            return new GetReceipts(expenseRepository, receiptRepository);
        }

        @Bean
        SubmitExpense submitExpense(ExpenseRepository expenseRepository) {
            return new SubmitExpense(expenseRepository);
        }

        @Bean
        GetProjects getProjects(ProjectRepository projectRepository) {
            return new GetProjects(projectRepository);
        }
    }
}
