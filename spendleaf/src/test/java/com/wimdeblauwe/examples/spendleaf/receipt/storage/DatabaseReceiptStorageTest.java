package com.wimdeblauwe.examples.spendleaf.receipt.storage;

import com.wimdeblauwe.examples.spendleaf.infrastructure.test.SpendleafDataJpaTest;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

@SpendleafDataJpaTest
class DatabaseReceiptStorageTest {

    private static final byte[] CONTENT = {37, 80, 68, 70, 45}; // %PDF-

    @Autowired
    private DatabaseReceiptStorage storage;

    @Test
    void testStoreAndLoad() throws Exception {
        ReceiptId id = new ReceiptId(UUID.randomUUID());

        storage.store(id, new ByteArrayResource(CONTENT));

        assertThat(storage.load(id).getContentAsByteArray()).isEqualTo(CONTENT);
    }

    @Test
    void testLoad_unknownId() {
        assertThatExceptionOfType(ReceiptNotFoundException.class)
                .isThrownBy(() -> storage.load(new ReceiptId(UUID.randomUUID())));
    }

    @Test
    void testDelete() {
        ReceiptId id = new ReceiptId(UUID.randomUUID());
        storage.store(id, new ByteArrayResource(CONTENT));

        storage.delete(id);

        assertThatExceptionOfType(ReceiptNotFoundException.class)
                .isThrownBy(() -> storage.load(id));
    }

    @Test
    void testDelete_unknownId() {
        assertThatNoException()
                .isThrownBy(() -> storage.delete(new ReceiptId(UUID.randomUUID())));
    }
}
