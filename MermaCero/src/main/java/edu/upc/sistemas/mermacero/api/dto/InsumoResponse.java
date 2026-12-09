package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record InsumoResponse(

        @Schema(description = "Identificador del insumo", example = "1")
        Long id,

        @Schema(description = "Nombre del insumo", example = "Papa amarilla")
        String nombre,

        @Schema(description = "Unidad de medida", example = "KG")
        UnidadMedida unidadMedida,

        @Schema(description = "Categoría del insumo", example = "Tubérculos")
        String categoria,

        @Schema(description = "Stock actual, suma de los lotes disponibles", example = "40.000")
        BigDecimal stockActual,

        @Schema(description = "Stock mínimo antes de generar alerta", example = "15")
        BigDecimal stockMinimo,

        @Schema(description = "Costo unitario del último lote comprado", example = "3.5000")
        BigDecimal costoUnitario
) {

    public static InsumoResponse desdeEntidad(Insumo insumo) {
        return new InsumoResponse(
                insumo.getId(),
                insumo.getNombre(),
                insumo.getUnidadMedida(),
                insumo.getCategoria(),
                insumo.getStockActual(),
                insumo.getStockMinimo(),
                insumo.getCostoUnitario());
    }
}
