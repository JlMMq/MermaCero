package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Merma;
import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MermaResponse(

        @Schema(description = "Identificador de la merma", example = "1")
        Long id,

        @Schema(description = "Identificador del insumo", example = "1")
        Long insumoId,

        @Schema(description = "Nombre del insumo", example = "Papa amarilla")
        String insumoNombre,

        @Schema(description = "Identificador del lote", example = "1")
        Long loteId,

        @Schema(description = "Unidad de medida del insumo", example = "KG")
        UnidadMedida unidadMedida,

        @Schema(description = "Cantidad perdida", example = "2.500")
        BigDecimal cantidad,

        @Schema(description = "Motivo de la merma", example = "VENCIMIENTO")
        MotivoMerma motivo,

        @Schema(description = "Costo de la pérdida en soles, cantidad por costo unitario del lote", example = "8.75")
        BigDecimal costo,

        @Schema(description = "Fecha en que se registró la merma", example = "2026-12-09")
        LocalDate fecha,

        @Schema(description = "Nombre del usuario que registró la merma", example = "Administrador")
        String usuarioNombre
) {

    public static MermaResponse desdeEntidad(Merma merma) {
        return new MermaResponse(
                merma.getId(),
                merma.getInsumo().getId(),
                merma.getInsumo().getNombre(),
                merma.getLote().getId(),
                merma.getInsumo().getUnidadMedida(),
                merma.getCantidad(),
                merma.getMotivo(),
                merma.getCosto(),
                merma.getFecha(),
                merma.getUsuario().getNombre());
    }
}
