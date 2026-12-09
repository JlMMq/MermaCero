package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoteCompraResponse(

        @Schema(description = "Identificador del lote", example = "1")
        Long id,

        @Schema(description = "Identificador del insumo", example = "1")
        Long insumoId,

        @Schema(description = "Nombre del insumo", example = "Papa amarilla")
        String insumoNombre,

        @Schema(description = "Unidad de medida del insumo", example = "KG")
        UnidadMedida unidadMedida,

        @Schema(description = "Cantidad comprada", example = "25.000")
        BigDecimal cantidad,

        @Schema(description = "Costo unitario en soles", example = "3.5000")
        BigDecimal costoUnitario,

        @Schema(description = "Fecha de vencimiento del lote", example = "2027-01-15")
        LocalDate fechaVencimiento
) {

    public static LoteCompraResponse desdeEntidad(Lote lote) {
        return new LoteCompraResponse(
                lote.getId(),
                lote.getInsumo().getId(),
                lote.getInsumo().getNombre(),
                lote.getInsumo().getUnidadMedida(),
                lote.getCantidadInicial(),
                lote.getCostoUnitario(),
                lote.getFechaVencimiento());
    }
}
