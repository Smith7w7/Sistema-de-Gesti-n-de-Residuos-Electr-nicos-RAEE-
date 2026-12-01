package com.example.demo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Respuesta paginada genérica con metadatos de navegación")
public class PageResponse<T> {

    @Schema(description = "Lista de elementos de la página actual")
    private List<T> content;

    @Schema(description = "Número de página actual (base 0)", example = "0")
    private int page;

    @Schema(description = "Cantidad máxima de elementos por página", example = "5")
    private int size;

    @Schema(description = "Total de registros encontrados", example = "12")
    private long totalElements;

    @Schema(description = "Cantidad total de páginas disponibles", example = "3")
    private int totalPages;

    @Schema(description = "Indica si es la primera página", example = "true")
    private boolean first;

    @Schema(description = "Indica si es la última página", example = "false")
    private boolean last;

    @Schema(description = "Indica si la página actual no contiene registros", example = "false")
    private boolean empty;

    public static <T> PageResponse<T> from(Page<T> springPage) {
        return new PageResponse<>(
                springPage.getContent(),
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages(),
                springPage.isFirst(),
                springPage.isLast(),
                springPage.isEmpty()
        );
    }
}

