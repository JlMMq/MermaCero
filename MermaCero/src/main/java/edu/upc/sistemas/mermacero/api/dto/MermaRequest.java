package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record MermaRequest(

        @Schema(description = "Identificador del lote afectado", example = "1")
        @NotNull Long loteId,

        @Schema(description = "Cantidad perdida, mayor que 0 y sin superar lo disponible del lote", example = "2.500")
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal cantidad,

        @Schema(description = "Motivo de la merma: VENCIMIENTO, DETERIORO, ERROR_PREPARACION u OTRO", example = "VENCIMIENTO")
        @NotNull MotivoMerma motivo
) {
}
