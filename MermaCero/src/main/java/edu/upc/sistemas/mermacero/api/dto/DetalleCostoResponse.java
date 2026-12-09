package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.servicio.CostoPlato;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record DetalleCostoResponse(

        @Schema(description = "Identificador del insumo", example = "1")
        Long insumoId,

        @Schema(description = "Nombre del insumo", example = "Papa amarilla")
        String insumoNombre,

        @Schema(description = "Unidad de medida del insumo", example = "KG")
        UnidadMedida unidadMedida,

        @Schema(description = "Cantidad del insumo por porción", example = "0.300")
        BigDecimal cantidad,

        @Schema(description = "Costo unitario actual del insumo", example = "3.5000")
        BigDecimal costoUnitario,

        @Schema(description = "Cantidad por costo unitario, con 2 decimales", example = "1.05")
        BigDecimal subtotal
) {

    public static DetalleCostoResponse desdeLinea(CostoPlato.LineaCosto linea) {
        return new DetalleCostoResponse(
                linea.insumo().getId(),
                linea.insumo().getNombre(),
                linea.insumo().getUnidadMedida(),
                linea.cantidad(),
                linea.insumo().getCostoUnitario(),
                linea.subtotal());
    }
}
