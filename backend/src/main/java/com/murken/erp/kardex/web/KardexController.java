package com.murken.erp.kardex.web;

import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexFiltro;
import com.murken.erp.kardex.dto.KardexPageResponse;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.shared.FechaFiltroParser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kardex")
public class KardexController {

    private final KardexService kardexService;

    public KardexController(KardexService kardexService) {
        this.kardexService = kardexService;
    }

    @GetMapping
    public KardexPageResponse consultar(
            @RequestParam(required = false) ItemTipoKardex itemTipo,
            @RequestParam(required = false) Long insumoId,
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) Integer capacidadBarrilLitros,
            @RequestParam(required = false) TipoMovimientoKardex tipoMovimiento,
            @RequestParam(required = false) OrigenMovimientoKardex origenTipo,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        KardexFiltro filtro = new KardexFiltro(
                itemTipo,
                insumoId,
                cervezaId,
                capacidadBarrilLitros,
                tipoMovimiento,
                origenTipo,
                FechaFiltroParser.parsear(desde, false),
                FechaFiltroParser.parsear(hasta, true)
        );
        return kardexService.consultar(filtro, page, size);
    }
}
