package com.murken.erp.compras.domain;

import jakarta.persistence.Column;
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
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "insumo_id", nullable = false, updatable = false)
    private Long insumoId;

    @Column(name = "cantidad", nullable = false, precision = 12, scale = 3, updatable = false)
    private BigDecimal cantidad;

    @Column(name = "costo_unitario", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal costoUnitario;

    @Column(name = "costo_total", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal costoTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoCompra estado = EstadoCompra.ACTIVA;

    @Column(name = "fecha", nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Column(name = "observacion", length = 255, updatable = false)
    private String observacion;

    @Column(name = "anulada_en")
    private OffsetDateTime anuladaEn;

    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @Column(name = "anulado_por", length = 100)
    private String anuladoPor;

    protected Compra() {
    }

    public Compra(
            Long insumoId,
            BigDecimal cantidad,
            BigDecimal costoUnitario,
            BigDecimal costoTotal,
            String observacion
    ) {
        this.insumoId = Objects.requireNonNull(insumoId, "El insumo es obligatorio");
        this.cantidad = normalizarCantidadPositiva(cantidad);
        this.costoUnitario = normalizarMontoNoNegativo(costoUnitario, "El costo unitario");
        this.costoTotal = normalizarMontoNoNegativo(costoTotal, "El costo total");
        this.estado = EstadoCompra.ACTIVA;
        this.observacion = normalizarTextoOpcional(observacion, "La observación");
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.fecha = ahora;
        this.createdAt = ahora;
    }

    public void anular(String motivo, OffsetDateTime anuladaEn) {
        if (this.estado == EstadoCompra.ANULADA) {
            throw new CompraYaAnuladaException(this.id);
        }
        String motivoNormalizado = normalizarTextoObligatorio(motivo, "El motivo de anulación");
        this.estado = EstadoCompra.ANULADA;
        this.anuladaEn = Objects.requireNonNull(anuladaEn, "La fecha de anulación es obligatoria");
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
            this.estado = EstadoCompra.ACTIVA;
        }
    }

    private static BigDecimal normalizarCantidadPositiva(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad de compra debe ser mayor a 0");
        }
        BigDecimal normalizada = cantidad.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad de compra debe ser mayor a 0");
        }
        return normalizada;
    }

    private static BigDecimal normalizarMontoNoNegativo(BigDecimal monto, String campo) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(campo + " no puede ser negativo");
        }
        return monto.setScale(2, RoundingMode.HALF_UP);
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

    public Long getInsumoId() {
        return insumoId;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public BigDecimal getCostoTotal() {
        return costoTotal;
    }

    public EstadoCompra getEstado() {
        return estado;
    }

    public OffsetDateTime getFecha() {
        return fecha;
    }

    public String getObservacion() {
        return observacion;
    }

    public OffsetDateTime getAnuladaEn() {
        return anuladaEn;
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
