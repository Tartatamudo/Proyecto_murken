package com.murken.erp.kardex.dto;

import java.util.List;

public record KardexPageResponse(
        List<KardexMovimientoResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
