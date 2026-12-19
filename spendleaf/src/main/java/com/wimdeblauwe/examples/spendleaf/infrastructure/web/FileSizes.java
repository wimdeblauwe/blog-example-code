package com.wimdeblauwe.examples.spendleaf.infrastructure.web;

import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

import java.util.Locale;

/**
 * Formats the size of a file for people to read, like {@code 2.4 MB}.
 * Templates use it as {@code ${@fileSizes.format(receipt.size)}}.
 */
@Component("fileSizes")
public class FileSizes {
    private static final long KB = DataSize.ofKilobytes(1).toBytes();
    private static final long MB = DataSize.ofMegabytes(1).toBytes();

    public String format(DataSize size) {
        long bytes = size.toBytes();
        if (bytes < KB) {
            return bytes + " B";
        }
        if (bytes < MB) {
            return Math.round((double) bytes / KB) + " KB";
        }
        return String.format(Locale.ENGLISH, "%.1f MB", (double) bytes / MB);
    }
}
