package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.EstadoVenta;
import edu.upc.sistemas.mermacero.modelo.Venta;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VentaResponse(

        @Schema(description = "Identificador de la venta", example = "1")
        Long id,

        @Schema(description = "Fecha y hora de la venta", example = "2026-12-09T13:45:00")
        LocalDateTime fechaHora,

        @Schema(description = "Total en soles, suma de los subtotales", example = "57.00")
        BigDecimal total,

        @Schema(description = "Estado de la venta", example = "REGISTRADA")
        EstadoVenta estado,

        @Schema(description = "Motivo de la anulación, nulo si la venta no está anulada", example = "El cliente se equivocó de plato")
        String motivoAnulacion,

        @Schema(description = "Fecha y hora de la anulación, nula si la venta no está anulada", example = "2026-12-09T14:10:00")
        LocalDateTime fechaAnulacion,

        @Schema(description = "Nombre del usuario que registró la venta", example = "Administrador")
        String usuarioNombre,

        @Schema(description = "Platos vendidos")
        List<DetalleVentaResponse> detalles
) {

    public static VentaResponse desdeEntidad(Venta venta) {
        return new VentaResponse(
                venta.getId(),
                venta.getFechaHora(),
                venta.getTotal(),
                venta.getEstado(),
                venta.getMotivoAnulacion(),
                venta.getFechaAnulacion(),
                venta.getUsuario().getNombre(),
                venta.getDetalles().stream().map(DetalleVentaResponse::desdeEntidad).toList());
    }
}
