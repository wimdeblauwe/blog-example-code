package com.wimdeblauwe.examples.spendleaf.receipt.storage;

import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * In-memory implementation for use case tests. Override a method to make the storage fail.
 */
public class InMemoryReceiptStorage implements ReceiptStorage {
    private final Map<ReceiptId, byte[]> values = new HashMap<>();

    @Override
    public void store(ReceiptId id, InputStreamSource content) {
        try (InputStream inputStream = content.getInputStream()) {
            values.put(id, inputStream.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Resource load(ReceiptId id) {
        byte[] content = values.get(id);
        if (content == null) {
            throw new ReceiptNotFoundException(id);
        }
        return new ByteArrayResource(content);
    }

    @Override
    public void delete(ReceiptId id) {
        values.remove(id);
    }

    public boolean contains(ReceiptId id) {
        return values.containsKey(id);
    }

    public int count() {
        return values.size();
    }

    public void deleteAll() {
        values.clear();
    }
}
