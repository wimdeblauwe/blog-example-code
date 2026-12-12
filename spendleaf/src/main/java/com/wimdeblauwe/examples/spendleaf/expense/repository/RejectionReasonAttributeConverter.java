package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.RejectionReason;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.jspecify.annotations.Nullable;

@Converter(autoApply = true)
class RejectionReasonAttributeConverter implements AttributeConverter<RejectionReason, String> {
    // Only a rejected expense has a reason, so both directions handle null
    @Override
    public @Nullable String convertToDatabaseColumn(@Nullable RejectionReason attribute) {
        return attribute != null ? attribute.value() : null;
    }

    @Override
    public @Nullable RejectionReason convertToEntityAttribute(@Nullable String dbData) {
        return dbData != null ? new RejectionReason(dbData) : null;
    }
}
