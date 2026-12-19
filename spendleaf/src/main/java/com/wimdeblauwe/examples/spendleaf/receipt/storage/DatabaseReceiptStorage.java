package com.wimdeblauwe.examples.spendleaf.receipt.storage;

import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/**
 * Stores the content of the receipts in the {@code receipt_content} table.
 * The table has no foreign key to {@code receipt}: it plays the part of an object storage in the same database.
 */
@Repository
class DatabaseReceiptStorage implements ReceiptStorage {
    private final JdbcClient jdbcClient;

    DatabaseReceiptStorage(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void store(ReceiptId id, InputStreamSource content) {
        // A receipt is at most a few MB, so reading it into memory is fine
        try (InputStream inputStream = content.getInputStream()) {
            jdbcClient.sql("INSERT INTO receipt_content (receipt_id, content) VALUES (:id, :content)")
                    .param("id", id.getId())
                    .param("content", inputStream.readAllBytes())
                    .update();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Resource load(ReceiptId id) {
        byte[] content = jdbcClient.sql("SELECT content FROM receipt_content WHERE receipt_id = :id")
                .param("id", id.getId())
                .query(byte[].class)
                .optional()
                .orElseThrow(() -> new ReceiptNotFoundException(id));
        return new ByteArrayResource(content);
    }

    @Override
    public void delete(ReceiptId id) {
        jdbcClient.sql("DELETE FROM receipt_content WHERE receipt_id = :id")
                .param("id", id.getId())
                .update();
    }
}
