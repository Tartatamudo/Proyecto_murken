package com.murken.erp.shared;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

public final class PaginacionUtils {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 50;
    public static final int MAX_SIZE = 100;

    public static final String HEADER_PAGE = "X-Page";
    public static final String HEADER_SIZE = "X-Size";
    public static final String HEADER_TOTAL_COUNT = "X-Total-Count";
    public static final String HEADER_TOTAL_PAGES = "X-Total-Pages";

    private PaginacionUtils() {
    }

    public static Pageable crearPageable(int page, int size, Sort sort) {
        if (page < 0) {
            throw new IllegalArgumentException("El número de página no puede ser negativo");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("El tamaño de página debe estar entre 1 y " + MAX_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }

    public static <T> ResponseEntity<List<T>> responderPagina(Page<?> pagina, List<T> contenido) {
        return ResponseEntity.ok()
                .header(HEADER_PAGE, String.valueOf(pagina.getNumber()))
                .header(HEADER_SIZE, String.valueOf(pagina.getSize()))
                .header(HEADER_TOTAL_COUNT, String.valueOf(pagina.getTotalElements()))
                .header(HEADER_TOTAL_PAGES, String.valueOf(pagina.getTotalPages()))
                .body(contenido);
    }
}
