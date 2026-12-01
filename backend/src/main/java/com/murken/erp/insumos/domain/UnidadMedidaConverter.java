package com.murken.erp.insumos.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class UnidadMedidaConverter implements AttributeConverter<UnidadMedida, String> {

    @Override
    public String convertToDatabaseColumn(UnidadMedida attribute) {
        return attribute == null ? null : attribute.getCodigo();
    }

    @Override
    public UnidadMedida convertToEntityAttribute(String dbData) {
        return dbData == null ? null : UnidadMedida.fromCodigo(dbData);
    }
}
