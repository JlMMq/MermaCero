package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.servicio.ResumenMermasMes;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record ResumenMermasMesResponse(

        @Schema(description = "Año del mes en curso", example = "2026")
        int anio,

        @Schema(description = "Mes en curso, de 1 a 12", example = "12")
        int mes,

        @Schema(description = "Costo total de las mermas del mes en soles", example = "125.40")
        BigDecimal costoTotal,

        @Schema(description = "Cantidad de mermas registradas en el mes", example = "8")
        long cantidadMermas
) {

    public static ResumenMermasMesResponse desdeResumen(ResumenMermasMes resumen) {
        return new ResumenMermasMesResponse(
                resumen.anio(),
                resumen.mes(),
                resumen.costoTotal(),
                resumen.cantidadMermas());
    }
}
