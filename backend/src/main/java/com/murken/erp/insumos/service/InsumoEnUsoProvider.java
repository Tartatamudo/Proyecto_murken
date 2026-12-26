package com.murken.erp.insumos.service;

/**
 * SPI implementado por módulos que referencian insumos (compras, recetas, kardex)
 * para validar inmutabilidad de {@code unidadMedida} sin introducir dependencias circulares.
 */
public interface InsumoEnUsoProvider {

    boolean estaEnUso(Long insumoId);
}
