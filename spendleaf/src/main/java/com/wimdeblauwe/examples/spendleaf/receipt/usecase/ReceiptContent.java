package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import org.springframework.core.io.Resource;

/**
 * A receipt with its content, to download.
 */
public record ReceiptContent(Receipt receipt, Resource content) {
}
