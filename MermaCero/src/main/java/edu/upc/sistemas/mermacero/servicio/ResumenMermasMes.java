package edu.upc.sistemas.mermacero.servicio;

import java.math.BigDecimal;

public record ResumenMermasMes(
        int anio,
        int mes,
        BigDecimal costoTotal,
        long cantidadMermas
) {
}
