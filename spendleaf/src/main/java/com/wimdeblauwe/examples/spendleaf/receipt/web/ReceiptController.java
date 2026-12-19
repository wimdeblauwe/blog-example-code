package com.wimdeblauwe.examples.spendleaf.receipt.web;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.AddReceipts;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.GetReceiptContent;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.GetReceipts;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.ReceiptContent;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.RemoveReceipt;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxResponse;
import io.github.wimdeblauwe.shadleaf.toast.Toast;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
class ReceiptController {
    private final AddReceipts addReceipts;
    private final GetReceipts getReceipts;
    private final GetReceiptContent getReceiptContent;
    private final RemoveReceipt removeReceipt;

    ReceiptController(AddReceipts addReceipts,
                      GetReceipts getReceipts,
                      GetReceiptContent getReceiptContent,
                      RemoveReceipt removeReceipt) {
        this.addReceipts = addReceipts;
        this.getReceipts = getReceipts;
        this.getReceiptContent = getReceiptContent;
        this.removeReceipt = removeReceipt;
    }

    @PostMapping("/expenses/{expenseId}/receipts")
    public String doAddReceipts(@PathVariable UUID expenseId,
                                @Valid @ModelAttribute("upload") UploadReceiptsFormData formData,
                                BindingResult bindingResult,
                                Principal principal,
                                HtmxRequest htmxRequest,
                                HtmxResponse htmxResponse,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Username owner = Username.of(principal);
        ExpenseId id = new ExpenseId(expenseId);
        if (bindingResult.hasErrors()) {
            return card(model, owner, id);
        }

        List<Receipt> receipts = addReceipts.execute(owner, formData.toParameters(id));
        Toast toast = Toast.success(receipts.size() == 1 ? "Receipt added" : receipts.size() + " receipts added")
                .withDescription(receipts.stream().map(Receipt::getFileName).collect(Collectors.joining(", ")));
        if (!htmxRequest.isHtmxRequest()) {
            // Without JavaScript, the browser posts the form itself: back to the edit page
            redirectAttributes.addFlashAttribute("toasts", List.of(toast));
            return "redirect:/expenses/" + expenseId;
        }
        htmxResponse.addTrigger("sl-toast", toast);
        // An empty form for the next upload
        model.addAttribute("upload", new UploadReceiptsFormData());
        return card(model, owner, id);
    }

    /**
     * The receipts of an expense, in the body of the dialog on the Approvals page.
     */
    @GetMapping("/expenses/{expenseId}/receipts")
    public String receipts(@PathVariable UUID expenseId,
                           Principal principal,
                           HttpServletRequest request,
                           Model model) {
        model.addAttribute("receipts", getReceipts.execute(Username.of(principal), request.isUserInRole("MANAGER"),
                                                           new ExpenseId(expenseId)));
        return "receipts/fragments :: dialog-content";
    }

    @DeleteMapping("/receipts/{id}")
    public String doRemoveReceipt(@PathVariable UUID id,
                                  Principal principal,
                                  HtmxResponse htmxResponse,
                                  Model model) {
        Username owner = Username.of(principal);
        Receipt receipt = removeReceipt.execute(owner, new ReceiptId(id));
        htmxResponse.addTrigger("sl-toast", Toast.success("Receipt removed").withDescription(receipt.getFileName()));
        model.addAttribute("upload", new UploadReceiptsFormData());
        return card(model, owner, receipt.getExpenseId());
    }

    @GetMapping("/receipts/{id}")
    public ResponseEntity<Resource> downloadReceipt(@PathVariable UUID id,
                                                    Principal principal,
                                                    HttpServletRequest request) {
        ReceiptContent content = getReceiptContent.execute(Username.of(principal), request.isUserInRole("MANAGER"),
                                                           new ReceiptId(id));
        Receipt receipt = content.receipt();
        return ResponseEntity.ok()
                .contentType(receipt.getContentType())
                // Always a download, never shown inside Spendleaf: the browser chose the content type, not us
                .headers(headers -> headers.setContentDisposition(
                        ContentDisposition.attachment()
                                .filename(receipt.getFileName(), StandardCharsets.UTF_8)
                                .build()))
                .body(content.content());
    }

    /**
     * The Receipts card, for the owner of the expense.
     */
    private String card(Model model, Username owner, ExpenseId expenseId) {
        model.addAttribute("expenseId", expenseId);
        model.addAttribute("receipts", getReceipts.execute(owner, false, expenseId));
        return "receipts/fragments :: card";
    }
}
