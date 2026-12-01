package com.murken.erp.kardex.repository;

import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexFiltro;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.dto.KardexPageResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KardexQueryRepository {

    private static final String BASE_FROM_CLAUSE = """
            FROM kardex_movimientos km
            LEFT JOIN insumos i ON i.id = km.insumo_id
            LEFT JOIN cervezas c ON c.id = km.cerveza_id
            LEFT JOIN barriles_stock bs ON bs.id = km.barril_stock_id
            LEFT JOIN cervezas cb ON cb.id = bs.cerveza_id
            """;

    private static final String SELECT_PROJECTION = """
            SELECT
                km.id,
                km.fecha,
                km.item_tipo,
                km.insumo_id,
                km.cerveza_id,
                km.barril_stock_id,
                km.tipo_movimiento,
                km.origen_tipo,
                km.origen_id,
                km.cantidad,
                km.saldo_resultante,
                km.descripcion,
                i.nombre AS insumo_nombre,
                i.unidad_medida AS insumo_unidad,
                c.nombre AS cerveza_nombre,
                bs.capacidad_litros AS barril_capacidad,
                cb.nombre AS barril_cerveza_nombre
            """;

    private static final RowMapper<KardexMovimientoResponse> ROW_MAPPER = KardexQueryRepository::mapRow;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public KardexQueryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public KardexPageResponse buscar(KardexFiltro filtro, int page, int size) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String whereClause = construirWhere(filtro, params);

        String countSql = "SELECT COUNT(*) " + BASE_FROM_CLAUSE + whereClause;
        Long totalObj = jdbcTemplate.queryForObject(countSql, params, Long.class);
        long totalElements = totalObj != null ? totalObj : 0L;

        if (totalElements == 0L) {
            return new KardexPageResponse(
                    List.of(),
                    page,
                    size,
                    0L,
                    0,
                    page == 0,
                    true
            );
        }

        long offset = (long) page * size;
        MapSqlParameterSource pageParams = new MapSqlParameterSource(params.getValues());
        pageParams.addValue("limit", size);
        pageParams.addValue("offset", offset);

        String dataSql = SELECT_PROJECTION
                + BASE_FROM_CLAUSE
                + whereClause
                + " ORDER BY km.fecha DESC, km.id DESC LIMIT :limit OFFSET :offset";

        List<KardexMovimientoResponse> content = jdbcTemplate.query(dataSql, pageParams, ROW_MAPPER);
        int totalPages = (int) ((totalElements + size - 1) / size);
        boolean first = page == 0;
        boolean last = page >= totalPages - 1;

        return new KardexPageResponse(
                content,
                page,
                size,
                totalElements,
                totalPages,
                first,
                last
        );
    }

    public List<KardexMovimientoResponse> listarRecientes(int limite) {
        String sql = SELECT_PROJECTION
                + BASE_FROM_CLAUSE
                + " ORDER BY km.fecha DESC, km.id DESC LIMIT :limit";
        MapSqlParameterSource params = new MapSqlParameterSource("limit", limite);
        return jdbcTemplate.query(sql, params, ROW_MAPPER);
    }

    public Optional<KardexMovimientoResponse> buscarPorId(Long id) {
        String sql = SELECT_PROJECTION
                + BASE_FROM_CLAUSE
                + " WHERE km.id = :id";
        MapSqlParameterSource params = new MapSqlParameterSource("id", id);
        return jdbcTemplate.query(sql, params, ROW_MAPPER).stream().findFirst();
    }

    private static String construirWhere(KardexFiltro filtro, MapSqlParameterSource params) {
        if (filtro == null) {
            return "";
        }

        List<String> conditions = new ArrayList<>();
        if (filtro.itemTipo() != null) {
            conditions.add("km.item_tipo = :itemTipo");
            params.addValue("itemTipo", filtro.itemTipo().name());
        }
        if (filtro.insumoId() != null) {
            conditions.add("km.insumo_id = :insumoId");
            params.addValue("insumoId", filtro.insumoId());
        }
        if (filtro.cervezaId() != null) {
            conditions.add("(km.cerveza_id = :cervezaId OR bs.cerveza_id = :cervezaId)");
            params.addValue("cervezaId", filtro.cervezaId());
        }
        if (filtro.capacidadBarrilLitros() != null) {
            conditions.add("bs.capacidad_litros = :capacidadBarrilLitros");
            params.addValue("capacidadBarrilLitros", filtro.capacidadBarrilLitros());
        }
        if (filtro.tipoMovimiento() != null) {
            conditions.add("km.tipo_movimiento = :tipoMovimiento");
            params.addValue("tipoMovimiento", filtro.tipoMovimiento().name());
        }
        if (filtro.origenTipo() != null) {
            conditions.add("km.origen_tipo = :origenTipo");
            params.addValue("origenTipo", filtro.origenTipo().name());
        }
        if (filtro.desde() != null) {
            conditions.add("km.fecha >= :desde");
            params.addValue("desde", filtro.desde());
        }
        if (filtro.hasta() != null) {
            conditions.add("km.fecha <= :hasta");
            params.addValue("hasta", filtro.hasta());
        }

        if (conditions.isEmpty()) {
            return "";
        }
        return " WHERE " + String.join(" AND ", conditions);
    }

    private static KardexMovimientoResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        ItemTipoKardex itemTipo = ItemTipoKardex.valueOf(rs.getString("item_tipo"));
        Long insumoId = rs.getObject("insumo_id", Long.class);
        Long cervezaId = rs.getObject("cerveza_id", Long.class);
        Long barrilStockId = rs.getObject("barril_stock_id", Long.class);

        Integer capacidadBarrilLitros = null;
        String itemNombre;
        String unidadMedida;

        switch (itemTipo) {
            case INSUMO -> {
                itemNombre = rs.getString("insumo_nombre");
                unidadMedida = rs.getString("insumo_unidad");
            }
            case CERVEZA -> {
                itemNombre = rs.getString("cerveza_nombre");
                unidadMedida = "L";
            }
            case BARRIL -> {
                Integer barrilCapacidad = rs.getObject("barril_capacidad", Integer.class);
                String barrilCervezaNombre = rs.getString("barril_cerveza_nombre");
                capacidadBarrilLitros = barrilCapacidad;
                itemNombre = barrilCervezaNombre != null && barrilCapacidad != null
                        ? barrilCervezaNombre + " (Barril " + barrilCapacidad + " L)"
                        : null;
                unidadMedida = "barril";
            }
            default -> throw new IllegalStateException("Tipo de ítem no soportado: " + itemTipo);
        }

        return new KardexMovimientoResponse(
                rs.getObject("id", Long.class),
                rs.getObject("fecha", OffsetDateTime.class),
                itemTipo,
                insumoId,
                cervezaId,
                barrilStockId,
                capacidadBarrilLitros,
                itemNombre,
                unidadMedida,
                TipoMovimientoKardex.valueOf(rs.getString("tipo_movimiento")),
                OrigenMovimientoKardex.valueOf(rs.getString("origen_tipo")),
                rs.getObject("origen_id", Long.class),
                normalizarEscala(rs.getBigDecimal("cantidad")),
                normalizarEscala(rs.getBigDecimal("saldo_resultante")),
                rs.getString("descripcion")
        );
    }

    private static BigDecimal normalizarEscala(BigDecimal valor) {
        return valor != null ? valor.setScale(3, RoundingMode.HALF_UP) : null;
    }
}
