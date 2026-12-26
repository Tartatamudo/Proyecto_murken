package com.murken.erp.kardex.repository;

import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexFiltro;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Repositorio de consultas paginadas exclusivo del módulo {@code kardex}.
 * Solo consulta la tabla {@code kardex_movimientos} sin JOINs directos a otros módulos.
 */
@Repository
public class KardexQueryRepository {

    private static final String BASE_FROM_CLAUSE = " FROM kardex_movimientos km ";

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
                km.descripcion
            """;

    public record KardexRawRow(
            Long id,
            OffsetDateTime fecha,
            ItemTipoKardex itemTipo,
            Long insumoId,
            Long cervezaId,
            Long barrilStockId,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
    }

    public record KardexRawPage(List<KardexRawRow> content, long totalElements) {
    }

    private static final RowMapper<KardexRawRow> ROW_MAPPER = KardexQueryRepository::mapRow;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public KardexQueryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public KardexRawPage buscar(
            KardexFiltro filtro,
            Collection<Long> barrilStockIdsFiltro,
            int page,
            int size
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String whereClause = construirWhere(filtro, barrilStockIdsFiltro, params);
        if (whereClause == null) {
            return new KardexRawPage(List.of(), 0L);
        }

        String countSql = "SELECT COUNT(*) " + BASE_FROM_CLAUSE + whereClause;
        Long totalObj = jdbcTemplate.queryForObject(countSql, params, Long.class);
        long totalElements = totalObj != null ? totalObj : 0L;

        if (totalElements == 0L) {
            return new KardexRawPage(List.of(), 0L);
        }

        long offset = (long) page * size;
        MapSqlParameterSource pageParams = new MapSqlParameterSource(params.getValues());
        pageParams.addValue("limit", size);
        pageParams.addValue("offset", offset);

        String dataSql = SELECT_PROJECTION
                + BASE_FROM_CLAUSE
                + whereClause
                + " ORDER BY km.fecha DESC, km.id DESC LIMIT :limit OFFSET :offset";

        List<KardexRawRow> content = jdbcTemplate.query(dataSql, pageParams, ROW_MAPPER);
        return new KardexRawPage(content, totalElements);
    }

    public List<KardexRawRow> listarRecientes(int limite) {
        String sql = SELECT_PROJECTION
                + BASE_FROM_CLAUSE
                + " ORDER BY km.fecha DESC, km.id DESC LIMIT :limit";
        MapSqlParameterSource params = new MapSqlParameterSource("limit", limite);
        return jdbcTemplate.query(sql, params, ROW_MAPPER);
    }

    public Optional<KardexRawRow> buscarPorId(Long id) {
        String sql = SELECT_PROJECTION
                + BASE_FROM_CLAUSE
                + " WHERE km.id = :id";
        MapSqlParameterSource params = new MapSqlParameterSource("id", id);
        return jdbcTemplate.query(sql, params, ROW_MAPPER).stream().findFirst();
    }

    /**
     * Retorna {@code null} cuando el filtro no puede producir resultados (p. ej. sin barriles coincidentes).
     */
    private static String construirWhere(
            KardexFiltro filtro,
            Collection<Long> barrilStockIdsFiltro,
            MapSqlParameterSource params
    ) {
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
        if (filtro.capacidadBarrilLitros() != null) {
            if (barrilStockIdsFiltro == null || barrilStockIdsFiltro.isEmpty()) {
                return null;
            }
            conditions.add("km.barril_stock_id IN (:barrilStockIds)");
            params.addValue("barrilStockIds", barrilStockIdsFiltro);
        }
        if (filtro.cervezaId() != null) {
            params.addValue("cervezaId", filtro.cervezaId());
            if (barrilStockIdsFiltro != null && !barrilStockIdsFiltro.isEmpty()) {
                conditions.add("(km.cerveza_id = :cervezaId OR km.barril_stock_id IN (:barrilStockIdsCerveza))");
                params.addValue("barrilStockIdsCerveza", barrilStockIdsFiltro);
            } else {
                conditions.add("km.cerveza_id = :cervezaId");
            }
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

    private static KardexRawRow mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new KardexRawRow(
                rs.getObject("id", Long.class),
                rs.getObject("fecha", OffsetDateTime.class),
                ItemTipoKardex.valueOf(rs.getString("item_tipo")),
                rs.getObject("insumo_id", Long.class),
                rs.getObject("cerveza_id", Long.class),
                rs.getObject("barril_stock_id", Long.class),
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
