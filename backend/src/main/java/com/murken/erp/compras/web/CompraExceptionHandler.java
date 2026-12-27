package com.murken.erp.compras.web;

import com.murken.erp.compras.domain.CompraNotFoundException;
import com.murken.erp.compras.domain.CompraYaAnuladaException;
import com.murken.erp.compras.domain.CostoTotalInconsistenteException;
import com.murken.erp.compras.domain.InsumoInactivoCompraException;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.domain.StockInsuficienteException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = CompraController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CompraExceptionHandler {

    @ExceptionHandler(CompraNotFoundException.class)
    public ProblemDetail handleCompraNotFound(CompraNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Compra no encontrada");
        return problem;
    }

    @ExceptionHandler(InsumoNotFoundException.class)
    public ProblemDetail handleInsumoNotFound(InsumoNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Insumo no encontrado");
        return problem;
    }

    @ExceptionHandler(InsumoInactivoCompraException.class)
    public ProblemDetail handleInsumoInactivo(InsumoInactivoCompraException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Insumo inactivo");
        problem.setProperty("insumoId", ex.getInsumoId());
        return problem;
    }

    @ExceptionHandler(CompraYaAnuladaException.class)
    public ProblemDetail handleCompraYaAnulada(CompraYaAnuladaException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Compra ya anulada");
        problem.setProperty("compraId", ex.getCompraId());
        return problem;
    }

    @ExceptionHandler(StockInsuficienteException.class)
    public ProblemDetail handleStockInsuficiente(StockInsuficienteException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock insuficiente");
        problem.setProperty("insumoId", ex.getInsumoId());
        problem.setProperty("stockActual", ex.getStockActual());
        problem.setProperty("cantidadSolicitada", ex.getCantidadSolicitada());
        return problem;
    }

    @ExceptionHandler(CostoTotalInconsistenteException.class)
    public ProblemDetail handleCostoTotalInconsistente(CostoTotalInconsistenteException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Datos inválidos");
        problem.setProperty("errors", Map.of("costoTotal", ex.getMessage()));
        return problem;
    }
}
