package com.murken.erp.ventas.web;

import com.murken.erp.barriles.domain.BarrilStockNotFoundException;
import com.murken.erp.barriles.domain.BarrilesInsuficientesException;
import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import com.murken.erp.ventas.domain.CervezaInactivaVentaException;
import com.murken.erp.ventas.domain.PrecioTotalInconsistenteException;
import com.murken.erp.ventas.domain.VentaNotFoundException;
import com.murken.erp.ventas.domain.VentaYaAnuladaException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = VentaController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class VentaExceptionHandler {

    @ExceptionHandler(VentaNotFoundException.class)
    public ProblemDetail handleVentaNotFound(VentaNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Venta no encontrada");
        return problem;
    }

    @ExceptionHandler(CervezaNotFoundException.class)
    public ProblemDetail handleCervezaNotFound(CervezaNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Cerveza no encontrada");
        return problem;
    }

    @ExceptionHandler(BarrilStockNotFoundException.class)
    public ProblemDetail handleBarrilStockNotFound(BarrilStockNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Stock de barriles no encontrado");
        return problem;
    }

    @ExceptionHandler(StockLitrosInsuficienteException.class)
    public ProblemDetail handleStockLitrosInsuficiente(StockLitrosInsuficienteException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock a granel insuficiente");
        problem.setProperty("cervezaId", ex.getCervezaId());
        problem.setProperty("stockLitros", ex.getStockLitros());
        problem.setProperty("litrosSolicitados", ex.getLitrosSolicitados());
        return problem;
    }

    @ExceptionHandler(BarrilesInsuficientesException.class)
    public ProblemDetail handleBarrilesInsuficientes(BarrilesInsuficientesException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock de barriles insuficiente");
        problem.setProperty("cervezaId", ex.getCervezaId());
        problem.setProperty("capacidadLitros", ex.getCapacidadLitros().getLitros());
        problem.setProperty("disponibles", ex.getDisponibles());
        problem.setProperty("solicitados", ex.getSolicitados());
        return problem;
    }

    @ExceptionHandler(VentaYaAnuladaException.class)
    public ProblemDetail handleVentaYaAnulada(VentaYaAnuladaException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Venta ya anulada");
        problem.setProperty("ventaId", ex.getVentaId());
        return problem;
    }

    @ExceptionHandler(CervezaInactivaVentaException.class)
    public ProblemDetail handleCervezaInactiva(CervezaInactivaVentaException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Cerveza inactiva");
        problem.setProperty("cervezaId", ex.getCervezaId());
        return problem;
    }

    @ExceptionHandler(PrecioTotalInconsistenteException.class)
    public ProblemDetail handlePrecioTotalInconsistente(PrecioTotalInconsistenteException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Datos inválidos");
        problem.setProperty("errors", Map.of("precioTotal", ex.getMessage()));
        return problem;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String detalle = "El parámetro '" + ex.getName() + "' tiene un valor inválido";
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problem.setTitle("Parámetro inválido");
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud JSON es inválido o tiene un formato incorrecto"
        );
        problem.setTitle("Datos inválidos");
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Solicitud inválida");
        return problem;
    }
}
