package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record VentaRequest(

        @Schema(description = "Platos vendidos, al menos uno y sin repetir ninguno")
        @NotEmpty List<@Valid DetalleVentaRequest> detalles
) {
}
