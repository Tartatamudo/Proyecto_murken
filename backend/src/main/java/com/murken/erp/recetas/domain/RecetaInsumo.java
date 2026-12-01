package com.murken.erp.recetas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "receta_insumos")
public class RecetaInsumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receta_id", nullable = false)
    private Receta receta;

    @Column(name = "insumo_id", nullable = false)
    private Long insumoId;

    @Column(name = "cantidad", nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    protected RecetaInsumo() {
    }

    RecetaInsumo(Receta receta, Long insumoId, BigDecimal cantidad) {
        if (receta == null) {
            throw new IllegalArgumentException("La receta es obligatoria");
        }
        if (insumoId == null) {
            throw new IllegalArgumentException("El identificador del insumo es obligatorio");
        }
        this.receta = receta;
        this.insumoId = insumoId;
        this.cantidad = normalizarCantidadPositiva(cantidad);
    }

    void actualizarCantidad(BigDecimal cantidad) {
        this.cantidad = normalizarCantidadPositiva(cantidad);
    }

    private static BigDecimal normalizarCantidadPositiva(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad del insumo debe ser mayor a 0");
        }
        BigDecimal normalizada = cantidad.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad del insumo debe ser mayor a 0");
        }
        return normalizada;
    }

    public Long getId() {
        return id;
    }

    public Receta getReceta() {
        return receta;
    }

    public Long getInsumoId() {
        return insumoId;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }
}
