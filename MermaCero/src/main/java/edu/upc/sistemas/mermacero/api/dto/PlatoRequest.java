package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PlatoRequest(

        @Schema(description = "Nombre único del plato", example = "Lomo saltado")
        @NotBlank @Size(max = 100) String nombre,

        @Schema(description = "Categoría del plato", example = "Platos de fondo")
        @NotBlank @Size(max = 50) String categoria,

        @Schema(description = "Precio de venta en soles, mayor que 0", example = "28.50")
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal precioVenta
) {
}
