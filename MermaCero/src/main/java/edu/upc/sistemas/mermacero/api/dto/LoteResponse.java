package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record LoteResponse(

        @Schema(description = "Identificador del lote", example = "1")
        Long id,

        @Schema(description = "Identificador del insumo", example = "1")
        Long insumoId,

        @Schema(description = "Nombre del insumo", example = "Papa amarilla")
        String insumoNombre,

        @Schema(description = "Unidad de medida del insumo", example = "KG")
        UnidadMedida unidadMedida,

        @Schema(description = "Cantidad que queda disponible en el lote", example = "12.500")
        BigDecimal cantidadDisponible,

        @Schema(description = "Fecha de vencimiento del lote", example = "2026-12-14")
        LocalDate fechaVencimiento,

        @Schema(description = "Días que faltan para vencer; 0 si vence hoy y negativo si ya venció", example = "5")
        long diasRestantes
) {

    public static LoteResponse desdeEntidad(Lote lote) {
        return new LoteResponse(
                lote.getId(),
                lote.getInsumo().getId(),
                lote.getInsumo().getNombre(),
                lote.getInsumo().getUnidadMedida(),
                lote.getCantidadDisponible(),
                lote.getFechaVencimiento(),
                ChronoUnit.DAYS.between(LocalDate.now(), lote.getFechaVencimiento()));
    }
}
