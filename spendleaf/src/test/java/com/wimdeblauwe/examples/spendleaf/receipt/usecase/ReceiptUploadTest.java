package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ReceiptUploadTest {

    private static final ByteArrayResource CONTENT = new ByteArrayResource(new byte[]{1, 2, 3});

    @Test
    void testAllowedContentType_parametersDontMatter() {
        ReceiptUpload upload = new ReceiptUpload("scan.pdf", MediaType.parseMediaType("application/pdf;version=1.7"),
                                                 DataSize.ofBytes(3), CONTENT);

        assertThat(upload.fileName()).isEqualTo("scan.pdf");
    }

    @Test
    void testContentTypeNotAllowed() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReceiptUpload("notes.txt", MediaType.TEXT_PLAIN, DataSize.ofBytes(3), CONTENT));
    }

    @Test
    void testEmptyFile() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReceiptUpload("scan.pdf", MediaType.APPLICATION_PDF, DataSize.ofBytes(0), CONTENT));
    }

    @Test
    void testTooLarge() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReceiptUpload("scan.pdf", MediaType.APPLICATION_PDF,
                                                    DataSize.ofBytes(DataSize.ofMegabytes(10).toBytes() + 1), CONTENT));
    }
}
