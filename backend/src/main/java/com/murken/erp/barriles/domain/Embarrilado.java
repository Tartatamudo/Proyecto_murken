package com.murken.erp.barriles.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Entity
@Table(name = "embarrilados")
public class Embarrilado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cerveza_id", nullable = false, updatable = false)
    private Long cervezaId;

    @Column(name = "barril_stock_id", nullable = false, updatable = false)
    private Long barrilStockId;

    @Convert(converter = CapacidadBarrilConverter.class)
    @Column(name = "capacidad_litros", nullable = false, updatable = false)
    private CapacidadBarril capacidadLitros;

    @Column(name = "cantidad_barriles", nullable = false, updatable = false)
    private int cantidadBarriles;

    @Column(name = "litros_totales", nullable = false, precision = 12, scale = 3, updatable = false)
    private BigDecimal litrosTotales;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoEmbarrilado estado = EstadoEmbarrilado.ACTIVO;

    @Column(name = "fecha", nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Column(name = "observacion", length = 255, updatable = false)
    private String observacion;

    @Column(name = "anulado_en")
    private OffsetDateTime anuladoEn;

    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @Column(name = "anulado_por", length = 100)
    private String anuladoPor;

    protected Embarrilado() {
    }

    public Embarrilado(
            Long cervezaId,
            Long barrilStockId,
            CapacidadBarril capacidadLitros,
            int cantidadBarriles,
            BigDecimal litrosTotales,
            String observacion
    ) {
        this.cervezaId = Objects.requireNonNull(cervezaId, "La cerveza es obligatoria");
        this.barrilStockId = Objects.requireNonNull(barrilStockId, "El stock de barril es obligatorio");
        this.capacidadLitros = Objects.requireNonNull(capacidadLitros, "La capacidad del barril es obligatoria");
        if (cantidadBarriles <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles debe ser mayor a 0");
        }
        this.cantidadBarriles = cantidadBarriles;
        this.litrosTotales = normalizarLitrosPositivos(litrosTotales);
        this.estado = EstadoEmbarrilado.ACTIVO;
        this.observacion = normalizarTextoOpcional(observacion, "La observación");
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.fecha = ahora;
        this.createdAt = ahora;
    }

    public void anular(String motivo, OffsetDateTime anuladoEn) {
        if (this.estado == EstadoEmbarrilado.ANULADO) {
            throw new EmbarriladoYaAnuladoException(this.id);
        }
        String motivoNormalizado = normalizarTextoObligatorio(motivo, "El motivo de anulación");
        this.estado = EstadoEmbarrilado.ANULADO;
        this.anuladoEn = Objects.requireNonNull(anuladoEn, "La fecha de anulación es obligatoria");
        this.motivoAnulacion = motivoNormalizado;
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        if (this.createdAt == null) {
            this.createdAt = ahora;
        }
        if (this.fecha == null) {
            this.fecha = this.createdAt;
        }
        if (this.estado == null) {
            this.estado = EstadoEmbarrilado.ACTIVO;
        }
    }

    private static BigDecimal normalizarLitrosPositivos(BigDecimal litros) {
        if (litros == null || litros.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los litros totales deben ser mayores a 0");
        }
        BigDecimal normalizados = litros.setScale(3, RoundingMode.HALF_UP);
        if (normalizados.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los litros totales deben ser mayores a 0");
        }
        return normalizados;
    }

    private static String normalizarTextoOpcional(String valor, String campo) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            return null;
        }
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(campo + " no puede superar los 255 caracteres");
        }
        return limpio;
    }

    private static String normalizarTextoObligatorio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " es obligatorio");
        }
        String limpio = valor.trim();
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(campo + " no puede superar los 255 caracteres");
        }
        return limpio;
    }

    public Long getId() {
        return id;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public Long getBarrilStockId() {
        return barrilStockId;
    }

    public CapacidadBarril getCapacidadLitros() {
        return capacidadLitros;
    }

    public int getCantidadBarriles() {
        return cantidadBarriles;
    }

    public BigDecimal getLitrosTotales() {
        return litrosTotales;
    }

    public EstadoEmbarrilado getEstado() {
        return estado;
    }

    public OffsetDateTime getFecha() {
        return fecha;
    }

    public String getObservacion() {
        return observacion;
    }

    public OffsetDateTime getAnuladoEn() {
        return anuladoEn;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = normalizarTextoOpcional(createdBy, "El actor de creación");
    }

    public void setAnuladoPor(String anuladoPor) {
        this.anuladoPor = normalizarTextoOpcional(anuladoPor, "El actor de anulación");
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getAnuladoPor() {
        return anuladoPor;
    }
}
