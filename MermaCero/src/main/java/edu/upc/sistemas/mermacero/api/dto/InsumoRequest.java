package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InsumoRequest(

        @Schema(description = "Nombre único del insumo", example = "Papa amarilla")
        @NotBlank @Size(max = 100) String nombre,

        @Schema(description = "Unidad de medida", example = "KG")
        @NotNull UnidadMedida unidadMedida,

        @Schema(description = "Categoría del insumo", example = "Tubérculos")
        @NotBlank @Size(max = 50) String categoria,

        @Schema(description = "Stock mínimo antes de generar alerta", example = "15")
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal stockMinimo
) {
}
