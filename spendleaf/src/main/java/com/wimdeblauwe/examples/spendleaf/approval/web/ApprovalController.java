package com.wimdeblauwe.examples.spendleaf.approval.web;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.ApproveExpenses;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.GetExpensesToApprove;
import com.wimdeblauwe.examples.spendleaf.expense.usecase.RejectExpenses;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.IdAndName;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.IdAndNameCollection;
import com.wimdeblauwe.examples.spendleaf.project.usecase.GetProjects;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.CountReceipts;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxResponse;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxReswap;
import io.github.wimdeblauwe.shadleaf.toast.Toast;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Controller
@RequestMapping("/approvals")
class ApprovalController {
    private final GetExpensesToApprove getExpensesToApprove;
    private final ApproveExpenses approveExpenses;
    private final RejectExpenses rejectExpenses;
    private final GetProjects getProjects;
    private final CountReceipts countReceipts;

    ApprovalController(GetExpensesToApprove getExpensesToApprove,
                       ApproveExpenses approveExpenses,
                       RejectExpenses rejectExpenses,
                       GetProjects getProjects,
                       CountReceipts countReceipts) {
        this.getExpensesToApprove = getExpensesToApprove;
        this.approveExpenses = approveExpenses;
        this.rejectExpenses = rejectExpenses;
        this.getProjects = getProjects;
        this.countReceipts = countReceipts;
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

    @GetMapping
    public String index(Pageable pageable, Principal principal, HtmxRequest htmxRequest, Model model) {
        addPage(model, getExpensesToApprove.execute(Username.of(principal), pageable));
        model.addAttribute("pageUrl", pageUrl());
        return wantsResults(htmxRequest) ? "approvals/index :: results" : "approvals/index";
    }

    /**
     * Approves the selected expenses: the Approve selected button above the table.
     */
    @PostMapping(params = "decision=approve")
    public String doApproveSelected(@RequestParam(name = "ids", required = false) @Nullable List<UUID> ids,
                                    Pageable pageable,
                                    Principal principal,
                                    HtmxRequest htmxRequest,
                                    HtmxResponse htmxResponse,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        Username manager = Username.of(principal);
        Toast toast;
        if (ids == null || ids.isEmpty()) {
            toast = Toast.info("Select the expenses first");
        } else {
            List<Expense> expenses = approveExpenses.execute(manager, ids.stream().map(ExpenseId::new).toList());
            toast = Toast.success(count(expenses) + " approved");
        }
        if (!htmxRequest.isHtmxRequest()) {
            redirectAttributes.addFlashAttribute("toasts", List.of(toast));
            return "redirect:" + pageUrl();
        }
        return results(manager, pageable, null, htmxResponse, model, toast);
    }

    /**
     * Approves one expense: the Approve item in the menu of its row.
     */
    @PostMapping(params = "approve")
    public String doApprove(@RequestParam("approve") UUID id,
                            Pageable pageable,
                            Principal principal,
                            HtmxRequest htmxRequest,
                            HtmxResponse htmxResponse,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        Username manager = Username.of(principal);
        ExpenseId expenseId = new ExpenseId(id);
        List<Expense> before = getExpensesToApprove.execute(manager, pageable).getContent();
        Expense expense = approveExpenses.execute(manager, List.of(expenseId)).getFirst();
        Toast toast = Toast.success("Expense approved").withDescription(expense.getDescription());
        if (!htmxRequest.isHtmxRequest()) {
            redirectAttributes.addFlashAttribute("toasts", List.of(toast));
            return "redirect:" + pageUrl();
        }
        return results(manager, pageable, focusAfter(before, expenseId), htmxResponse, model, toast);
    }

    /**
     * The form with the reason for the rejection, in the body of the dialog. For one expense from the menu of its row,
     * or for the selected expenses.
     */
    @GetMapping("/reject")
    public String rejectForm(@RequestParam(name = "ids", required = false) @Nullable List<UUID> ids,
                             @RequestParam(name = "fromRowMenu", defaultValue = "false") boolean fromRowMenu,
                             HtmxRequest htmxRequest,
                             Model model) {
        model.addAttribute("rejection", RejectExpensesFormData.of(ids != null ? ids : List.of(), fromRowMenu));
        model.addAttribute("pageUrl", pageUrl(htmxRequest));
        return "approvals/fragments :: reject-form";
    }

    @PostMapping(params = "decision=reject")
    public String doReject(@Valid @ModelAttribute("rejection") RejectExpensesFormData formData,
                           BindingResult bindingResult,
                           Pageable pageable,
                           Principal principal,
                           HtmxResponse htmxResponse,
                           Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageUrl", pageUrl());
            return "approvals/fragments :: reject-form";
        }

        Username manager = Username.of(principal);
        List<ExpenseId> ids = formData.toExpenseIds();
        List<Expense> before = getExpensesToApprove.execute(manager, pageable).getContent();
        List<Expense> expenses = rejectExpenses.execute(manager, ids, formData.toRejectionReason());
        Toast toast = expenses.size() == 1
                ? Toast.success("Expense rejected").withDescription(expenses.getFirst().getDescription())
                : Toast.success(count(expenses) + " rejected");
        // The form in the dialog made the request, but the answer replaces the table
        htmxResponse.addTrigger("sl-dialog-close");
        htmxResponse.setRetarget("#approvals-results");
        htmxResponse.setReswap(HtmxReswap.outerHtml());
        // From the menu of a row, the focus goes to the row that takes its place: the row with the menu is gone.
        // After Reject selected, the dialog gives the focus back to that button
        return results(manager, pageable, formData.isFromRowMenu() ? focusAfter(before, ids.getFirst()) : null,
                       htmxResponse, model, toast);
    }

    /**
     * The table again, without the expenses that were just approved or rejected, and a toast.
     */
    private String results(Username manager,
                           Pageable pageable,
                           @Nullable Function<Page<Expense>, @Nullable ExpenseId> focus,
                           HtmxResponse htmxResponse,
                           Model model,
                           Toast toast) {
        Page<Expense> page = getExpensesToApprove.execute(manager, pageable);
        String pageUrl = pageUrl();
        if (page.isEmpty() && page.getNumber() > 0) {
            // The decided expenses were the last ones on the last page: show the page before it
            page = getExpensesToApprove.execute(manager, pageable.withPage(Math.max(page.getTotalPages() - 1, 0)));
            pageUrl = UriComponentsBuilder.fromUriString(pageUrl).replaceQueryParam("page", page.getNumber()).toUriString();
            htmxResponse.setReplaceUrl(pageUrl);
        }
        addPage(model, page);
        model.addAttribute("pageUrl", pageUrl);
        model.addAttribute("focusExpense", focus != null ? focus.apply(page) : null);
        htmxResponse.addTrigger("sl-toast", toast);
        return "approvals/index :: results";
    }

    /**
     * The expenses of the page, and the number of receipts of each one for the paperclip in its row.
     */
    private void addPage(Model model, Page<Expense> page) {
        model.addAttribute("page", page);
        model.addAttribute("receiptCounts", countReceipts.execute(page.map(Expense::getId).getContent()));
    }

    /**
     * The expense whose menu button gets the focus after the decided expense left the table: the one now in its
     * place, or the last one on the page when the decided expense was the last. {@code null} when the page is empty.
     */
    private static Function<Page<Expense>, @Nullable ExpenseId> focusAfter(List<Expense> before, ExpenseId decided) {
        return after -> {
            if (after.isEmpty()) {
                return null;
            }
            int index = before.stream().map(Expense::getId).toList().indexOf(decided);
            return after.getContent().get(Math.min(Math.max(index, 0), after.getNumberOfElements() - 1)).getId();
        };
    }

    private static String count(List<Expense> expenses) {
        return expenses.size() == 1 ? "1 expense" : expenses.size() + " expenses";
    }

    /**
     * The paging links below the table target the results. Every other request wants the whole page.
     */
    private static boolean wantsResults(HtmxRequest htmxRequest) {
        return htmxRequest.isHtmxRequest() && "div#approvals-results".equals(htmxRequest.getTarget());
    }

    /**
     * The address of this page with its paging, {@code /approvals?page=1&size=10}: the form posts there, so the answer
     * knows which page to show.
     */
    private static String pageUrl() {
        return UriComponentsBuilder.fromPath("/approvals")
                .query(ServletUriComponentsBuilder.fromCurrentRequest().build().getQuery())
                .toUriString();
    }

    /**
     * The address of the page that opens the dialog, with its paging. htmx sends it in the {@code HX-Current-URL}
     * header.
     */
    private static String pageUrl(HtmxRequest htmxRequest) {
        String currentUrl = htmxRequest.getCurrentUrl();
        String query = currentUrl != null ? UriComponentsBuilder.fromUriString(currentUrl).build().getQuery() : null;
        return UriComponentsBuilder.fromPath("/approvals").query(query).toUriString();
    }
}
