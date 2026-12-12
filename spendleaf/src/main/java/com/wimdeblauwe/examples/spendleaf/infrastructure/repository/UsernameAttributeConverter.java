package com.wimdeblauwe.examples.spendleaf.infrastructure.repository;

import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
class UsernameAttributeConverter implements AttributeConverter<Username, String> {
    @Override
    public String convertToDatabaseColumn(Username attribute) {
        return attribute.value();
    }

    @Override
    public Username convertToEntityAttribute(String dbData) {
        return new Username(dbData);
    }
}
