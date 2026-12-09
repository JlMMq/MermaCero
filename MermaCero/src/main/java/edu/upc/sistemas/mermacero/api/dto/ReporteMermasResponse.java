package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.servicio.ReporteMermas;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReporteMermasResponse(

        @Schema(description = "Fecha inicial del reporte, inclusive", example = "2026-12-01")
        LocalDate desde,

        @Schema(description = "Fecha final del reporte, inclusive", example = "2026-12-31")
        LocalDate hasta,

        @Schema(description = "Costo total de las mermas del rango en soles", example = "125.40")
        BigDecimal costoTotal,

        @Schema(description = "Mermas agrupadas por insumo y motivo, de mayor a menor costo")
        List<Fila> filas,

        @Schema(description = "Costo total por motivo, de mayor a menor")
        List<CostoMotivoResponse> porMotivo
) {

    public record Fila(

            @Schema(description = "Identificador del insumo", example = "1")
            Long insumoId,

            @Schema(description = "Nombre del insumo", example = "Papa amarilla")
            String insumoNombre,

            @Schema(description = "Unidad de medida del insumo", example = "KG")
            UnidadMedida unidadMedida,

            @Schema(description = "Motivo de la merma", example = "VENCIMIENTO")
            MotivoMerma motivo,

            @Schema(description = "Cantidad total perdida", example = "12.500")
            BigDecimal cantidad,

            @Schema(description = "Costo total de la pérdida en soles", example = "43.75")
            BigDecimal costo
    ) {
    }

    public record CostoMotivoResponse(

            @Schema(description = "Motivo de la merma", example = "VENCIMIENTO")
            MotivoMerma motivo,

            @Schema(description = "Costo total del motivo en soles", example = "80.00")
            BigDecimal costo
    ) {
    }

    public static ReporteMermasResponse desdeReporte(ReporteMermas reporte) {
        return new ReporteMermasResponse(
                reporte.desde(),
                reporte.hasta(),
                reporte.costoTotal(),
                reporte.filas().stream()
                        .map(fila -> new Fila(
                                fila.insumoId(),
                                fila.insumoNombre(),
                                fila.unidadMedida(),
                                fila.motivo(),
                                fila.cantidad(),
                                fila.costo()))
                        .toList(),
                reporte.porMotivo().stream()
                        .map(costo -> new CostoMotivoResponse(costo.motivo(), costo.costo()))
                        .toList());
    }
}
