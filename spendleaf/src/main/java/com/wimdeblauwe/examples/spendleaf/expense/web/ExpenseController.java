package com.wimdeblauwe.examples.spendleaf.expense.web;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseCategory;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.CreateExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.DeleteExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.EditExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.GetExpense;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.GetExpenses;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.SubmitExpense;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.EditMode;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.IdAndName;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.IdAndNameCollection;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.usecase.GetProjects;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.GetReceipts;
import com.wimdeblauwe.examples.spendleaf.receipt.web.UploadReceiptsFormData;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxResponse;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxReswap;
import io.github.wimdeblauwe.shadleaf.toast.Toast;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Controller
@RequestMapping("/expenses")
class ExpenseController {
    // The properties of the <sl:table-head sort="..."> columns
    private static final Set<String> SORTABLE = Set.of("description", "date", "category", "project", "amount", "status");

    private final GetExpenses getExpenses;
    private final GetExpense getExpense;
    private final CreateExpense createExpense;
    private final EditExpense editExpense;
    private final DeleteExpense deleteExpense;
    private final SubmitExpense submitExpense;
    private final GetProjects getProjects;
    private final GetReceipts getReceipts;

    ExpenseController(GetExpenses getExpenses,
                      GetExpense getExpense,
                      CreateExpense createExpense,
                      EditExpense editExpense,
                      DeleteExpense deleteExpense,
                      SubmitExpense submitExpense,
                      GetProjects getProjects,
                      GetReceipts getReceipts) {
        this.getExpenses = getExpenses;
        this.getExpense = getExpense;
        this.createExpense = createExpense;
        this.editExpense = editExpense;
        this.deleteExpense = deleteExpense;
        this.submitExpense = submitExpense;
        this.getProjects = getProjects;
        this.getReceipts = getReceipts;
    }

    @InitBinder
    void initBinder(WebDataBinder binder) {
        // Trims text input, and turns an empty field into null
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @ModelAttribute("projects")
    public IdAndNameCollection projects() {
        return new IdAndNameCollection(getProjects.execute().stream()
                                               .map(project -> new IdAndName(project.getId().getId(), project.getName()))
                                               .toList());
    }

    @ModelAttribute("categories")
    public List<ExpenseCategory> categories() {
        return List.of(ExpenseCategory.values());
    }

    @ModelAttribute("statuses")
    public List<ExpenseStatus> statuses() {
        return List.of(ExpenseStatus.values());
    }

    @ModelAttribute("statusVariants")
    public Map<ExpenseStatus, String> statusVariants() {
        // The variant of the <sl:badge> that shows the status of an expense
        return Map.of(ExpenseStatus.DRAFT, "outline",
                      ExpenseStatus.SUBMITTED, "secondary",
                      ExpenseStatus.APPROVED, "default",
                      ExpenseStatus.REJECTED, "destructive");
    }

    @GetMapping
    public String index(@ModelAttribute("search") ExpenseSearchFormData search,
                        @SortDefault(sort = "date", direction = Sort.Direction.DESC) Pageable pageable,
                        Principal principal,
                        HtmxRequest htmxRequest,
                        Model model) {
        if (!isSortable(pageable.getSort())) {
            return "redirect:" + ServletUriComponentsBuilder.fromCurrentRequest()
                    .replaceQueryParam("sort") // no values: removes the parameter, so @SortDefault applies
                    .replaceQueryParam("page") // a new sort starts on the first page
                    .build()
                    .toUriString();
        }
        model.addAttribute("page", getExpenses.execute(Username.of(principal), search.toFilter(), withStableOrder(pageable)));
        return wantsResults(htmxRequest) ? "expenses/index :: results" : "expenses/index";
    }

    @GetMapping("/create")
    public String createExpenseForm(Model model) {
        model.addAttribute("expense", CreateExpenseFormData.withDefaults());
        model.addAttribute("editMode", EditMode.CREATE);
        return "expenses/edit";
    }

    @PostMapping("/create")
    public String doCreateExpense(@Valid @ModelAttribute("expense") CreateExpenseFormData formData,
                                  BindingResult bindingResult,
                                  Principal principal,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("editMode", EditMode.CREATE);
            return "expenses/edit";
        }

        Expense expense = createExpense.execute(Username.of(principal), formData.toParameters());
        redirectAttributes.addFlashAttribute("toasts", List.of(
                Toast.success("Expense created").withDescription(expense.getDescription())));
        return "redirect:/expenses";
    }

    @GetMapping("/{id}")
    public String editExpenseForm(@PathVariable UUID id, Principal principal, HtmxRequest htmxRequest, Model model) {
        Expense expense = getExpense.execute(Username.of(principal), new ExpenseId(id));
        expense.validateIsDraft();
        model.addAttribute("expense", EditExpenseFormData.fromExpense(expense));
        model.addAttribute("editMode", EditMode.UPDATE);
        addReceiptsCard(model, principal, expense.getId());
        if (targets(htmxRequest, "expense-edit-body")) {
            return "expenses/fragments :: sheet-content";
        }
        return "expenses/edit";
    }

    @PostMapping("/{id}")
    public String doEditExpense(@PathVariable UUID id,
                                @Valid @ModelAttribute("expense") EditExpenseFormData formData,
                                BindingResult bindingResult,
                                Principal principal,
                                HtmxRequest htmxRequest,
                                HtmxResponse htmxResponse,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        boolean fromSheet = targets(htmxRequest, "expense-sheet-form");
        if (bindingResult.hasErrors()) {
            model.addAttribute("editMode", EditMode.UPDATE);
            if (fromSheet) {
                return "expenses/fragments :: sheet-form";
            }
            addReceiptsCard(model, principal, new ExpenseId(id));
            return "expenses/edit";
        }

        Expense expense = editExpense.execute(Username.of(principal), new ExpenseId(id), formData.toParameters());
        Toast toast = Toast.success("Expense updated").withDescription(expense.getDescription());
        if (fromSheet) {
            htmxResponse.addTrigger("sl-dialog-close");
            htmxResponse.addTrigger("sl-toast", toast);
            htmxResponse.setReswap(HtmxReswap.none());
            model.addAttribute("updatedExpense", expense);
            return "expenses/fragments :: row-oob";
        }
        redirectAttributes.addFlashAttribute("toasts", List.of(toast));
        return "redirect:/expenses";
    }

    @GetMapping("/{id}/delete")
    public String deleteExpenseDialog(@PathVariable UUID id, Principal principal, HtmxRequest htmxRequest, Model model) {
        Expense expense = getExpense.execute(Username.of(principal), new ExpenseId(id));
        expense.validateIsDraft();
        model.addAttribute("expense", expense);
        model.addAttribute("pageUrl", pageUrl(htmxRequest));
        return "expenses/fragments :: delete-dialog";
    }

    @PostMapping("/{id}/submit")
    public String doSubmitExpense(@PathVariable UUID id,
                                  Principal principal,
                                  HtmxResponse htmxResponse,
                                  Model model) {
        Expense expense = submitExpense.execute(Username.of(principal), new ExpenseId(id));
        htmxResponse.addTrigger("sl-toast", Toast.success("Expense submitted").withDescription(expense.getDescription()));
        htmxResponse.setReswap(HtmxReswap.none());
        model.addAttribute("updatedExpense", expense);
        return "expenses/fragments :: row-oob";
    }

    @PostMapping(params = "delete")
    public String doDeleteExpense(@RequestParam("delete") UUID id,
                                  @ModelAttribute("search") ExpenseSearchFormData search,
                                  @SortDefault(sort = "date", direction = Sort.Direction.DESC) Pageable pageable,
                                  Principal principal,
                                  HtmxResponse htmxResponse,
                                  Model model) {
        Username owner = Username.of(principal);
        ExpenseFilter filter = search.toFilter();
        List<Expense> before = getExpenses.execute(owner, filter, withStableOrder(pageable)).getContent();
        Expense expense = deleteExpense.execute(owner, new ExpenseId(id));
        Page<Expense> page = getExpenses.execute(owner, filter, withStableOrder(pageable));
        if (page.isEmpty() && page.getNumber() > 0) {
            // The deleted expense was the only one on the last page: show the page before it
            page = getExpenses.execute(owner, filter, withStableOrder(pageable.withPage(Math.max(page.getTotalPages() - 1, 0))));
            htmxResponse.setReplaceUrl(ServletUriComponentsBuilder.fromCurrentRequest()
                                               .replaceQueryParam("page", page.getNumber())
                                               .build()
                                               .toUriString());
        }
        model.addAttribute("page", page);
        model.addAttribute("focusExpense", focusAfter(before, expense.getId(), page));

        htmxResponse.addTrigger("sl-dialog-close");
        htmxResponse.addTrigger("sl-toast", Toast.success("Expense deleted").withDescription(expense.getDescription()));
        if (page.getTotalElements() == 0 && search.isEmpty()) {
            // The last expense is gone: the page shows "No expenses yet", without the search and the New expense
            // button in the header, as a page load would
            model.addAttribute("lastExpenseDeleted", true);
            return "expenses/fragments :: last-expense-deleted";
        }
        return "expenses/index :: results";
    }

    /**
     * What the Receipts card on the edit page needs. Only the owner edits an expense, so never as a manager.
     */
    private void addReceiptsCard(Model model, Principal principal, ExpenseId id) {
        model.addAttribute("expenseId", id);
        model.addAttribute("receipts", getReceipts.execute(Username.of(principal), false, id));
        model.addAttribute("upload", new UploadReceiptsFormData());
    }

    /**
     * The search form and the sort and page links of the table target the results. Every other request wants the
     * whole page: a normal request, a boosted link (the body is its target) and going back or forward in the history.
     */
    private static boolean wantsResults(HtmxRequest htmxRequest) {
        return htmxRequest.isHtmxRequest() && "div#expenses-results".equals(htmxRequest.getTarget());
    }

    /**
     * Whether htmx sent the request to swap its answer into the element with the given id.
     */
    private static boolean targets(HtmxRequest htmxRequest, String id) {
        return htmxRequest.isHtmxRequest()
               && htmxRequest.getTarget() != null // getTargetElementId() throws without an HX-Target header
               && id.equals(htmxRequest.getTargetElementId());
    }

    /**
     * The address of the page that asks to delete, with its search, sort and page: {@code /expenses?q=taxi&page=1}.
     * htmx sends it in the {@code HX-Current-URL} header.
     */
    private static String pageUrl(HtmxRequest htmxRequest) {
        String currentUrl = htmxRequest.getCurrentUrl();
        String query = currentUrl != null ? UriComponentsBuilder.fromUriString(currentUrl).build().getQuery() : null;
        return UriComponentsBuilder.fromPath("/expenses").query(query).build().toUriString();
    }

    /**
     * The expense whose menu button gets the focus after a delete: the one now in the place of the deleted expense,
     * or the last one on the page when the deleted expense was the last. {@code null} when the page is empty.
     */
    private static @Nullable ExpenseId focusAfter(List<Expense> before, ExpenseId deleted, Page<Expense> after) {
        if (after.isEmpty()) {
            return null;
        }
        int index = before.stream().map(Expense::getId).toList().indexOf(deleted);
        return after.getContent().get(Math.min(Math.max(index, 0), after.getNumberOfElements() - 1)).getId();
    }

    private static boolean isSortable(Sort sort) {
        return sort.stream().allMatch(order -> SORTABLE.contains(order.getProperty()));
    }

    /**
     * Adds the id as the last sort key, so rows with the same value don't move between pages.
     */
    private static Pageable withStableOrder(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                              pageable.getSort().and(Sort.by("id")));
    }
}
