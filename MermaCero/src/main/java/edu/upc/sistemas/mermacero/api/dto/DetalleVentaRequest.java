package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DetalleVentaRequest(

        @Schema(description = "Identificador del plato vendido", example = "1")
        @NotNull Long platoId,

        @Schema(description = "Cantidad de porciones, entera y mayor que 0", example = "2")
        @NotNull @Positive Integer cantidad
) {
}
