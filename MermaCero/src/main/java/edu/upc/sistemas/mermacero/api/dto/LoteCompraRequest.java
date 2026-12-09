package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoteCompraRequest(

        @Schema(description = "Identificador del insumo comprado", example = "1")
        @NotNull Long insumoId,

        @Schema(description = "Cantidad comprada, mayor que 0", example = "25.000")
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal cantidad,

        @Schema(description = "Costo unitario en soles, mayor que 0", example = "3.5000")
        @NotNull @Positive @Digits(integer = 8, fraction = 4) BigDecimal costoUnitario,

        @Schema(description = "Fecha de vencimiento del lote, no pasada", example = "2027-01-15")
        @NotNull @FutureOrPresent LocalDate fechaVencimiento
) {
}
