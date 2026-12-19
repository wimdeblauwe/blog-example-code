package com.wimdeblauwe.examples.spendleaf.receipt;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ReceiptNotFoundException extends RuntimeException {

    public ReceiptNotFoundException(ReceiptId id) {
        super("Receipt with id %s not found".formatted(id.getId()));
    }
}
