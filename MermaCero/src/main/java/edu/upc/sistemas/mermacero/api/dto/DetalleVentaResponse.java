package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.VentaDetalle;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record DetalleVentaResponse(

        @Schema(description = "Identificador del detalle", example = "1")
        Long id,

        @Schema(description = "Identificador del plato", example = "1")
        Long platoId,

        @Schema(description = "Nombre del plato", example = "Lomo saltado")
        String platoNombre,

        @Schema(description = "Cantidad de porciones vendidas", example = "2")
        Integer cantidad,

        @Schema(description = "Precio del plato al momento de la venta", example = "28.50")
        BigDecimal precioUnitario,

        @Schema(description = "Cantidad por precio unitario", example = "57.00")
        BigDecimal subtotal
) {

    public static DetalleVentaResponse desdeEntidad(VentaDetalle detalle) {
        return new DetalleVentaResponse(
                detalle.getId(),
                detalle.getPlato().getId(),
                detalle.getPlato().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad())));
    }
}
