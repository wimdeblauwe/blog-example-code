package com.wimdeblauwe.examples.spendleaf.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;

class FileSizesTest {

    private final FileSizes fileSizes = new FileSizes();

    @Test
    void testFormat() {
        assertThat(fileSizes.format(DataSize.ofBytes(512))).isEqualTo("512 B");
        assertThat(fileSizes.format(DataSize.ofBytes(1536))).isEqualTo("2 KB");
        assertThat(fileSizes.format(DataSize.ofKilobytes(120))).isEqualTo("120 KB");
        assertThat(fileSizes.format(DataSize.ofBytes(2_516_582))).isEqualTo("2.4 MB");
        assertThat(fileSizes.format(DataSize.ofMegabytes(10))).isEqualTo("10.0 MB");
    }
}
