package com.murken.erp.barriles.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class CapacidadBarrilConverter implements AttributeConverter<CapacidadBarril, Integer> {

    @Override
    public Integer convertToDatabaseColumn(CapacidadBarril attribute) {
        return attribute == null ? null : attribute.getLitros();
    }

    @Override
    public CapacidadBarril convertToEntityAttribute(Integer dbData) {
        return dbData == null ? null : CapacidadBarril.fromLitros(dbData);
    }
}
