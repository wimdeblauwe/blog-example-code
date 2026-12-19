package com.wimdeblauwe.examples.spendleaf.receipt.repository;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.util.unit.DataSize;

/**
 * Stores a size as the number of bytes.
 */
@Converter(autoApply = true)
class DataSizeAttributeConverter implements AttributeConverter<DataSize, Long> {
    @Override
    public Long convertToDatabaseColumn(DataSize attribute) {
        return attribute.toBytes();
    }

    @Override
    public DataSize convertToEntityAttribute(Long dbData) {
        return DataSize.ofBytes(dbData);
    }
}
