package com.wimdeblauwe.examples.spendleaf.expense;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RejectionReasonTest {

    @Test
    void validReason() {
        assertThat(new RejectionReason("The receipt is missing").value()).isEqualTo("The receipt is missing");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void reasonIsRequired(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new RejectionReason(value));
    }

    @Test
    void reasonIsAtMost500Characters() {
        assertThat(new RejectionReason("x".repeat(500)).value()).hasSize(500);
        assertThatIllegalArgumentException().isThrownBy(() -> new RejectionReason("x".repeat(501)));
    }
}
