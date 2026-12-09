package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;
import java.util.List;

public record CompraRequest(

        @Schema(description = "Identificador del proveedor", example = "1")
        @NotNull Long proveedorId,

        @Schema(description = "Fecha de la compra, no futura", example = "2026-12-09")
        @NotNull @PastOrPresent LocalDate fecha,

        @Schema(description = "Lotes comprados, al menos uno")
        @NotEmpty List<@Valid LoteCompraRequest> lotes
) {
}
