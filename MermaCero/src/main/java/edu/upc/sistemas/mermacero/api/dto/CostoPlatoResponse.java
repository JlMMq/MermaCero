package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.servicio.CostoPlato;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

public record CostoPlatoResponse(

        @Schema(description = "Identificador del plato", example = "1")
        Long platoId,

        @Schema(description = "Nombre del plato", example = "Lomo saltado")
        String platoNombre,

        @Schema(description = "Precio de venta en soles", example = "28.50")
        BigDecimal precioVenta,

        @Schema(description = "Insumos de la receta con su costo")
        List<DetalleCostoResponse> detalles,

        @Schema(description = "Suma de los costos de la receta, con 2 decimales", example = "9.45")
        BigDecimal costoEstimado,

        @Schema(description = "Margen en porcentaje del precio, nulo si el plato no tiene receta", example = "66.84")
        BigDecimal margen
) {

    public static CostoPlatoResponse desdeCosto(CostoPlato costo) {
        return new CostoPlatoResponse(
                costo.plato().getId(),
                costo.plato().getNombre(),
                costo.plato().getPrecioVenta(),
                costo.lineas().stream().map(DetalleCostoResponse::desdeLinea).toList(),
                costo.costoEstimado(),
                costo.margen());
    }
}
