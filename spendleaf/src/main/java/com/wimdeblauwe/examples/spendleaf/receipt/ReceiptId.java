package com.wimdeblauwe.examples.spendleaf.receipt;

import io.github.wimdeblauwe.jpearl.AbstractEntityId;

import java.util.UUID;

public class ReceiptId extends AbstractEntityId<UUID> {

    protected ReceiptId() {
    }

    public ReceiptId(UUID id) {
        super(id);
    }
}
