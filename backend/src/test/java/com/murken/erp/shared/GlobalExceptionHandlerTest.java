package com.murken.erp.shared;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapeaJsonInvalidoA400ProblemDetail() {
        ProblemDetail pd = handler.handleNotReadable(
                new HttpMessageNotReadableException("bad json", new MockHttpInputMessage(new byte[0]))
        );
        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Datos inválidos");
    }

    @Test
    void mapeaTypeMismatchA400ProblemDetail() {
        ProblemDetail pd = handler.handleTypeMismatch(
                new MethodArgumentTypeMismatchException("abc", Long.class, "insumoId", null, null)
        );
        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail()).contains("insumoId");
    }

    @Test
    void mapeaConflictoIntegridadA409ProblemDetail() {
        ProblemDetail pd = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("duplicate key")
        );
        assertThat(pd.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(pd.getTitle()).isEqualTo("Conflicto de integridad");
    }

    @Test
    void mapeaErrorInesperadoA500SinFiltrarDetallesInternos() {
        ProblemDetail pd = handler.handleUnexpected(new RuntimeException("secreto-bd-password"));
        assertThat(pd.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(pd.getTitle()).isEqualTo("Error interno del servidor");
        assertThat(pd.getDetail()).doesNotContain("secreto-bd-password");
    }
}
