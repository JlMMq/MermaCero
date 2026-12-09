package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RecetaDetalleRequest(

        @Schema(description = "Identificador del insumo", example = "1")
        @NotNull Long insumoId,

        @Schema(description = "Cantidad del insumo por porción, mayor que 0", example = "0.250")
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal cantidad
) {
}
