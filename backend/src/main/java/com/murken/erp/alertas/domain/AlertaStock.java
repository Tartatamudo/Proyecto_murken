package com.murken.erp.alertas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "alertas_stock")
public class AlertaStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "insumo_id", nullable = false, updatable = false)
    private Long insumoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoAlerta estado;

    @Column(name = "activa_insumo_id", unique = true)
    private Long activaInsumoId;

    @Column(name = "stock_actual_momento", nullable = false, precision = 12, scale = 3)
    private BigDecimal stockActualMomento;

    @Column(name = "stock_minimo_momento", nullable = false, precision = 12, scale = 3)
    private BigDecimal stockMinimoMomento;

    @Column(name = "creada_en", nullable = false, updatable = false)
    private OffsetDateTime creadaEn;

    @Column(name = "resuelta_en")
    private OffsetDateTime resueltaEn;

    protected AlertaStock() {
    }

    private AlertaStock(
            Long insumoId,
            EstadoAlerta estado,
            Long activaInsumoId,
            BigDecimal stockActualMomento,
            BigDecimal stockMinimoMomento,
            OffsetDateTime creadaEn,
            OffsetDateTime resueltaEn
    ) {
        if (insumoId == null || insumoId <= 0) {
            throw new IllegalArgumentException("El identificador del insumo debe ser mayor a 0");
        }
        this.insumoId = insumoId;
        this.estado = estado;
        this.activaInsumoId = activaInsumoId;
        this.stockActualMomento = normalizarCantidad(stockActualMomento, "El stock actual no puede ser nulo ni negativo");
        this.stockMinimoMomento = normalizarCantidad(stockMinimoMomento, "El stock mínimo no puede ser nulo ni negativo");
        this.creadaEn = (creadaEn != null) ? creadaEn : OffsetDateTime.now(ZoneOffset.UTC);
        this.resueltaEn = resueltaEn;
    }

    public static AlertaStock crearActiva(Long insumoId, BigDecimal stockActual, BigDecimal stockMinimo) {
        return new AlertaStock(
                insumoId,
                EstadoAlerta.ACTIVA,
                insumoId,
                stockActual,
                stockMinimo,
                OffsetDateTime.now(ZoneOffset.UTC),
                null
        );
    }

    public void actualizarValoresMomento(BigDecimal stockActual, BigDecimal stockMinimo) {
        if (this.estado != EstadoAlerta.ACTIVA) {
            throw new IllegalStateException("Solo se pueden actualizar los valores de una alerta activa");
        }
        this.stockActualMomento = normalizarCantidad(stockActual, "El stock actual no puede ser nulo ni negativo");
        this.stockMinimoMomento = normalizarCantidad(stockMinimo, "El stock mínimo no puede ser nulo ni negativo");
    }

    public void resolver(BigDecimal stockActual, BigDecimal stockMinimo, OffsetDateTime resueltaEn) {
        if (this.estado != EstadoAlerta.ACTIVA) {
            throw new IllegalStateException("Solo se puede resolver una alerta activa");
        }
        this.estado = EstadoAlerta.RESUELTA;
        this.activaInsumoId = null;
        this.resueltaEn = (resueltaEn != null) ? resueltaEn : OffsetDateTime.now(ZoneOffset.UTC);
        this.stockActualMomento = normalizarCantidad(stockActual, "El stock actual no puede ser nulo ni negativo");
        this.stockMinimoMomento = normalizarCantidad(stockMinimo, "El stock mínimo no puede ser nulo ni negativo");
    }

    private static BigDecimal normalizarCantidad(BigDecimal valor, String mensajeError) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        return valor.setScale(3, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public Long getInsumoId() {
        return insumoId;
    }

    public EstadoAlerta getEstado() {
        return estado;
    }

    public Long getActivaInsumoId() {
        return activaInsumoId;
    }

    public BigDecimal getStockActualMomento() {
        return stockActualMomento;
    }

    public BigDecimal getStockMinimoMomento() {
        return stockMinimoMomento;
    }

    public OffsetDateTime getCreadaEn() {
        return creadaEn;
    }

    public OffsetDateTime getResueltaEn() {
        return resueltaEn;
    }
}
