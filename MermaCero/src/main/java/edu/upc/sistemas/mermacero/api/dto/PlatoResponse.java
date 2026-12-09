package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.servicio.CostoPlato;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record PlatoResponse(

        @Schema(description = "Identificador del plato", example = "1")
        Long id,

        @Schema(description = "Nombre del plato", example = "Lomo saltado")
        String nombre,

        @Schema(description = "Categoría del plato", example = "Platos de fondo")
        String categoria,

        @Schema(description = "Precio de venta en soles", example = "28.50")
        BigDecimal precioVenta,

        @Schema(description = "Indica si el plato está disponible en la carta", example = "true")
        boolean activo,

        @Schema(description = "Costo estimado de la receta, 0.00 si no tiene receta", example = "9.45")
        BigDecimal costoEstimado,

        @Schema(description = "Margen en porcentaje del precio, nulo si el plato no tiene receta", example = "66.84")
        BigDecimal margen
) {

    public static PlatoResponse desdeEntidad(Plato plato, CostoPlato costo) {
        return new PlatoResponse(
                plato.getId(),
                plato.getNombre(),
                plato.getCategoria(),
                plato.getPrecioVenta(),
                plato.isActivo(),
                costo.costoEstimado(),
                costo.margen());
    }
}
