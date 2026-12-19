package com.wimdeblauwe.examples.spendleaf.receipt.web;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.web.FileSizes;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.InMemoryReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.ReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.InMemoryReceiptStorage;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.ReceiptStorage;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.AddReceipts;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.GetReceiptContent;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.GetReceipts;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.RemoveReceipt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionOperations;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.content;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ReceiptController.class)
@Import(FileSizes.class)
@WithMockUser(username = "alice") // the default owner of ExpenseMother
class ReceiptControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ExpenseRepository expenseRepository;
    @Autowired
    private InMemoryReceiptRepository receiptRepository;
    @Autowired
    private InMemoryReceiptStorage storage;

    @BeforeEach
    void setUp() {
        // The in-memory repositories are shared by all tests of this class
        expenseRepository.deleteAll();
        receiptRepository.deleteAll();
        storage.deleteAll();
    }

    @Test
    void testAddReceipts() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);

        String html = mockMvc.perform(multipart("/expenses/{id}/receipts", id.asString())
                                              .file(pdf("hotel-ghent.pdf"))
                                              .file(new MockMultipartFile("files", "taxi.png", "image/png",
                                                                          content("taxi.png")))
                                              .with(csrf())
                                              .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("receipts/fragments :: card"))
                .andExpect(header().string("HX-Trigger", containsString("2 receipts added")))
                .andReturn().getResponse().getContentAsString();

        assertThat(receiptRepository.findAllByExpenseId(id))
                .extracting(Receipt::getFileName)
                .containsExactly("hotel-ghent.pdf", "taxi.png");
        assertThat(html).contains("hotel-ghent.pdf", "taxi.png");
    }

    @Test
    void testAddReceipts_withoutJavaScriptRedirectsToTheEditPage() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);

        mockMvc.perform(multipart("/expenses/{id}/receipts", id.asString())
                                .file(pdf("hotel-ghent.pdf"))
                                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses/" + id.asString()))
                .andExpect(flash().attributeExists("toasts"));
    }

    @Test
    void testAddReceipts_noFile() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);

        // A form without a chosen file sends one empty part
        mockMvc.perform(multipart("/expenses/{id}/receipts", id.asString())
                                .file(new MockMultipartFile("files", "", "application/octet-stream", new byte[0]))
                                .with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("receipts/fragments :: card"))
                .andExpect(model().attributeHasFieldErrorCode("upload", "files", "NotEmptyFiles"))
                .andExpect(content().string(containsString("Choose at least one file.")));
        assertThat(receiptRepository.count()).isZero();
    }

    @Test
    void testAddReceipts_wrongContentType() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);

        mockMvc.perform(multipart("/expenses/{id}/receipts", id.asString())
                                .file(new MockMultipartFile("files", "notes.txt", "text/plain", content("notes.txt")))
                                .with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("upload", "files", "ReceiptContentTypes"))
                .andExpect(content().string(containsString("A receipt can only be a PDF, PNG or JPG file.")));
        assertThat(receiptRepository.count()).isZero();
    }

    @Test
    void testAddReceipts_expenseOfSomebodyElse() throws Exception {
        ExpenseId id = expenseRepository.nextId();
        expenseRepository.save(expense().id(id).owner(BOB).build());

        mockMvc.perform(multipart("/expenses/{id}/receipts", id.asString())
                                .file(pdf("hotel-ghent.pdf"))
                                .with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isNotFound());
        assertThat(storage.count()).isZero();
    }

    @Test
    void testAddReceipts_submittedExpense() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);

        mockMvc.perform(multipart("/expenses/{id}/receipts", id.asString())
                                .file(pdf("hotel-ghent.pdf"))
                                .with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isConflict());
    }

    @Test
    void testRemoveReceipt() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);
        Receipt receipt = saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(delete("/receipts/{id}", receipt.getId().asString())
                                .with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("receipts/fragments :: card"))
                .andExpect(header().string("HX-Trigger", containsString("Receipt removed")));

        assertThat(receiptRepository.count()).isZero();
        assertThat(storage.contains(receipt.getId())).isFalse();
    }

    @Test
    void testRemoveReceipt_receiptOfSomebodyElse() throws Exception {
        ExpenseId id = expenseRepository.nextId();
        expenseRepository.save(expense().id(id).owner(BOB).build());
        Receipt receipt = saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(delete("/receipts/{id}", receipt.getId().asString())
                                .with(csrf())
                                .header("HX-Request", "true"))
                .andExpect(status().isNotFound());
        assertThat(receiptRepository.count()).isOne();
    }

    @Test
    @WithMockUser(username = "carol", roles = {"EMPLOYEE", "MANAGER"})
    void testReceipts_managerOfSubmittedExpense() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);
        Receipt receipt = saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(get("/expenses/{id}/receipts", id.asString())
                                .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("receipts/fragments :: dialog-content"))
                .andExpect(content().string(containsString("receipt-" + receipt.getId().asString() + "-download")))
                // A manager can download a receipt, but not remove it
                .andExpect(content().string(not(containsString("receipt-" + receipt.getId().asString() + "-remove"))))
                // One under the other: the dialog is too narrow for a row
                .andExpect(content().string(containsString("data-width=\"full\"")));
    }

    @Test
    @WithMockUser(username = "carol", roles = {"EMPLOYEE", "MANAGER"})
    void testReceipts_noReceipts() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);

        mockMvc.perform(get("/expenses/{id}/receipts", id.asString())
                                .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("receipts-none")));
    }

    @Test
    @WithMockUser(username = "bob")
    void testReceipts_otherEmployee() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);
        saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(get("/expenses/{id}/receipts", id.asString())
                                .header("HX-Request", "true"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testDownloadReceipt() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);
        Receipt receipt = saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(get("/receipts/{id}", receipt.getId().asString()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("hotel-ghent.pdf")))
                .andExpect(content().bytes(content("hotel-ghent.pdf")));
    }

    @Test
    @WithMockUser(username = "carol", roles = {"EMPLOYEE", "MANAGER"})
    void testDownloadReceipt_managerOfSubmittedExpense() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);
        Receipt receipt = saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(get("/receipts/{id}", receipt.getId().asString()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "bob")
    void testDownloadReceipt_otherEmployee() throws Exception {
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);
        Receipt receipt = saveReceipt(id, "hotel-ghent.pdf");

        mockMvc.perform(get("/receipts/{id}", receipt.getId().asString()))
                .andExpect(status().isNotFound());
    }

    private ExpenseId saveExpense(ExpenseStatus status) {
        ExpenseId id = expenseRepository.nextId();
        expenseRepository.save(expense().id(id).owner(ALICE).status(status).build());
        return id;
    }

    private Receipt saveReceipt(ExpenseId expenseId, String fileName) {
        Receipt receipt = receipt(expenseId, fileName);
        receiptRepository.save(receipt);
        storage.store(receipt.getId(), new ByteArrayResource(content(fileName)));
        return receipt;
    }

    private static MockMultipartFile pdf(String fileName) {
        return new MockMultipartFile("files", fileName, "application/pdf", content(fileName));
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        ExpenseRepository expenseRepository() {
            return new InMemoryExpenseRepository(new InMemoryProjectRepository());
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
        AddReceipts addReceipts(ExpenseRepository expenseRepository,
                                ReceiptRepository receiptRepository,
                                ReceiptStorage receiptStorage) {
            return new AddReceipts(expenseRepository, receiptRepository, receiptStorage,
                                   TransactionOperations.withoutTransaction());
        }

        @Bean
        GetReceipts getReceipts(ExpenseRepository expenseRepository, ReceiptRepository receiptRepository) {
            return new GetReceipts(expenseRepository, receiptRepository);
        }

        @Bean
        GetReceiptContent getReceiptContent(ExpenseRepository expenseRepository,
                                            ReceiptRepository receiptRepository,
                                            ReceiptStorage receiptStorage) {
            return new GetReceiptContent(expenseRepository, receiptRepository, receiptStorage,
                                         TransactionOperations.withoutTransaction());
        }

        @Bean
        RemoveReceipt removeReceipt(ExpenseRepository expenseRepository,
                                    ReceiptRepository receiptRepository,
                                    ReceiptStorage receiptStorage) {
            return new RemoveReceipt(expenseRepository, receiptRepository, receiptStorage,
                                     TransactionOperations.withoutTransaction());
        }
    }
}
