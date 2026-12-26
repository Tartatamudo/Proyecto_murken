package com.murken.erp.produccion.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Entity
@Table(name = "producciones")
public class Produccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "receta_id", nullable = false, updatable = false)
    private Long recetaId;

    @Column(name = "cerveza_id", nullable = false, updatable = false)
    private Long cervezaId;

    @Column(name = "litros_producidos", nullable = false, precision = 12, scale = 3, updatable = false)
    private BigDecimal litrosProducidos;

    @Column(name = "fecha", nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Column(name = "observacion", length = 255, updatable = false)
    private String observacion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @OneToMany(mappedBy = "produccion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ProduccionInsumo> insumos = new ArrayList<>();

    protected Produccion() {
    }

    public Produccion(
            Long recetaId,
            Long cervezaId,
            BigDecimal litrosProducidos,
            String observacion,
            Map<Long, BigDecimal> insumosConsumidos
    ) {
        this.recetaId = Objects.requireNonNull(recetaId, "La receta es obligatoria");
        this.cervezaId = Objects.requireNonNull(cervezaId, "La cerveza es obligatoria");
        this.litrosProducidos = normalizarCantidadPositiva(litrosProducidos, "Los litros producidos deben ser mayor a 0");
        this.observacion = normalizarObservacion(observacion);
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.fecha = ahora;
        this.createdAt = ahora;

        if (insumosConsumidos == null || insumosConsumidos.isEmpty()) {
            throw new IllegalArgumentException("La producción debe incluir al menos un insumo consumido");
        }
        for (Map.Entry<Long, BigDecimal> entry : insumosConsumidos.entrySet()) {
            this.insumos.add(new ProduccionInsumo(this, entry.getKey(), entry.getValue()));
        }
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
    }

    private static BigDecimal normalizarCantidadPositiva(BigDecimal valor, String mensajeError) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        BigDecimal normalizado = valor.setScale(3, RoundingMode.HALF_UP);
        if (normalizado.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        return normalizado;
    }

    private static String normalizarObservacion(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            return null;
        }
        if (limpio.length() > 255) {
            throw new IllegalArgumentException("La observación no puede superar los 255 caracteres");
        }
        return limpio;
    }

    public Long getId() {
        return id;
    }

    public Long getRecetaId() {
        return recetaId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public BigDecimal getLitrosProducidos() {
        return litrosProducidos;
    }

    public OffsetDateTime getFecha() {
        return fecha;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = normalizarObservacion(createdBy);
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public List<ProduccionInsumo> getInsumos() {
        return Collections.unmodifiableList(insumos);
    }
}
