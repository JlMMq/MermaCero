package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Compra;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CompraResponse(

        @Schema(description = "Identificador de la compra", example = "1")
        Long id,

        @Schema(description = "Fecha de la compra", example = "2026-12-09")
        LocalDate fecha,

        @Schema(description = "Total en soles, suma de cantidad por costo unitario de cada lote", example = "87.50")
        BigDecimal total,

        @Schema(description = "Identificador del proveedor", example = "1")
        Long proveedorId,

        @Schema(description = "Razón social del proveedor", example = "Distribuidora Andina S.A.C.")
        String proveedorRazonSocial,

        @Schema(description = "Nombre del usuario que registró la compra", example = "Administrador")
        String usuarioNombre,

        @Schema(description = "Lotes creados por la compra")
        List<LoteCompraResponse> lotes
) {

    public static CompraResponse desdeEntidad(Compra compra) {
        return new CompraResponse(
                compra.getId(),
                compra.getFecha(),
                compra.getTotal(),
                compra.getProveedor().getId(),
                compra.getProveedor().getRazonSocial(),
                compra.getUsuario().getNombre(),
                compra.getLotes().stream().map(LoteCompraResponse::desdeEntidad).toList());
    }
}
