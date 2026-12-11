package com.agdi.model.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class SmallIntBooleanConverter implements AttributeConverter<Boolean, Short> {
    @Override
    public Short convertToDatabaseColumn(Boolean value) {
        return (short) (Boolean.TRUE.equals(value) ? 1 : 0);
    }

    @Override
    public Boolean convertToEntityAttribute(Short value) {
        return value != null && value == 1;
    }
}
