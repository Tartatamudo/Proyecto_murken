package com.murken.erp.produccion.domain;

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
import java.util.Objects;

@Entity
@Table(name = "produccion_insumos")
public class ProduccionInsumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produccion_id", nullable = false)
    private Produccion produccion;

    @Column(name = "insumo_id", nullable = false, updatable = false)
    private Long insumoId;

    @Column(name = "cantidad_consumida", nullable = false, precision = 12, scale = 3, updatable = false)
    private BigDecimal cantidadConsumida;

    protected ProduccionInsumo() {
    }

    ProduccionInsumo(Produccion produccion, Long insumoId, BigDecimal cantidadConsumida) {
        this.produccion = Objects.requireNonNull(produccion, "La producción es obligatoria");
        this.insumoId = Objects.requireNonNull(insumoId, "El identificador del insumo es obligatorio");
        this.cantidadConsumida = normalizarCantidadPositiva(cantidadConsumida);
    }

    private static BigDecimal normalizarCantidadPositiva(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad consumida del insumo debe ser mayor a 0");
        }
        BigDecimal normalizada = cantidad.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad consumida del insumo debe ser mayor a 0");
        }
        return normalizada;
    }

    public Long getId() {
        return id;
    }

    public Produccion getProduccion() {
        return produccion;
    }

    public Long getInsumoId() {
        return insumoId;
    }

    public BigDecimal getCantidadConsumida() {
        return cantidadConsumida;
    }
}
