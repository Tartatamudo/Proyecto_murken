package com.murken.erp.shared;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaginacionUtilsTest {

    @Test
    void creaPageableValidoYHeadersCorrectos() {
        Pageable pageable = PaginacionUtils.crearPageable(1, 2, Sort.by("id").descending());
        Page<String> page = new PageImpl<>(List.of("a", "b"), pageable, 5);

        ResponseEntity<List<String>> response = PaginacionUtils.responderPagina(page, page.getContent());

        assertThat(response.getBody()).containsExactly("a", "b");
        assertThat(response.getHeaders().getFirst(PaginacionUtils.HEADER_PAGE)).isEqualTo("1");
        assertThat(response.getHeaders().getFirst(PaginacionUtils.HEADER_SIZE)).isEqualTo("2");
        assertThat(response.getHeaders().getFirst(PaginacionUtils.HEADER_TOTAL_COUNT)).isEqualTo("5");
        assertThat(response.getHeaders().getFirst(PaginacionUtils.HEADER_TOTAL_PAGES)).isEqualTo("3");
    }

    @Test
    void rechazaPaginaNegativaOTamanoFueraDeRango() {
        assertThatThrownBy(() -> PaginacionUtils.crearPageable(-1, 10, Sort.unsorted()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PaginacionUtils.crearPageable(0, 0, Sort.unsorted()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PaginacionUtils.crearPageable(0, PaginacionUtils.MAX_SIZE + 1, Sort.unsorted()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
