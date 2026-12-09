package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record RecetaRequest(

        @Schema(description = "Insumos de la receta, sin repetir ninguno")
        @NotEmpty List<@Valid RecetaDetalleRequest> detalles
) {
}
