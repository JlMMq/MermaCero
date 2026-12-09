package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ErrorResponse(

        @Schema(description = "Fecha y hora en que ocurrió el error", example = "2026-12-09T09:30:00")
        LocalDateTime fechaHora,

        @Schema(description = "Código de estado HTTP", example = "404")
        int estado,

        @Schema(description = "Descripción del estado HTTP", example = "Not Found")
        String error,

        @Schema(description = "Detalle del error", example = "No existe un insumo con el ID 5.")
        String mensaje
) {
}
