package com.wimdeblauwe.examples.spendleaf.receipt.storage;

import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import org.springframework.core.io.InputStreamSource;
import org.springframework.core.io.Resource;

/**
 * Where the content of the receipts lives: the database for now, an object storage like Amazon S3 later.
 * <p>
 * An implementation can be outside the database, so never call it inside a transaction. The use cases store the
 * content before they save the receipt, and remove it after the receipt is deleted. When something goes wrong in
 * between, the worst that can happen is content without a receipt, never a receipt without content.
 */
public interface ReceiptStorage {

    /**
     * Stores the content under the id of the receipt.
     */
    void store(ReceiptId id, InputStreamSource content);

    /**
     * Loads the content of the receipt.
     *
     * @throws ReceiptNotFoundException when there is no content for the receipt
     */
    Resource load(ReceiptId id);

    /**
     * Removes the content of the receipt. Does nothing when there is no content for the receipt.
     */
    void delete(ReceiptId id);
}
