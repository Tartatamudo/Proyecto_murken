package com.murken.erp.barriles.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Entity
@Table(name = "barriles_stock")
public class BarrilStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cerveza_id", nullable = false, updatable = false)
    private Long cervezaId;

    @Convert(converter = CapacidadBarrilConverter.class)
    @Column(name = "capacidad_litros", nullable = false, updatable = false)
    private CapacidadBarril capacidadLitros;

    @Column(name = "cantidad_llenos", nullable = false)
    private int cantidadLlenos = 0;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected BarrilStock() {
    }

    public BarrilStock(Long cervezaId, CapacidadBarril capacidadLitros) {
        this.cervezaId = Objects.requireNonNull(cervezaId, "La cerveza es obligatoria");
        this.capacidadLitros = Objects.requireNonNull(capacidadLitros, "La capacidad del barril es obligatoria");
        this.cantidadLlenos = 0;
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public void sumarLlenos(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles a sumar debe ser mayor a 0");
        }
        this.cantidadLlenos = Math.addExact(this.cantidadLlenos, cantidad);
    }

    public void descontarLlenos(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles a descontar debe ser mayor a 0");
        }
        if (this.cantidadLlenos < cantidad) {
            throw new BarrilesInsuficientesException(
                    this.cervezaId,
                    this.capacidadLitros,
                    this.cantidadLlenos,
                    cantidad
            );
        }
        this.cantidadLlenos -= cantidad;
    }

    @PrePersist
    void prePersist() {
        if (this.updatedAt == null) {
            this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public CapacidadBarril getCapacidadLitros() {
        return capacidadLitros;
    }

    public int getCantidadLlenos() {
        return cantidadLlenos;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
