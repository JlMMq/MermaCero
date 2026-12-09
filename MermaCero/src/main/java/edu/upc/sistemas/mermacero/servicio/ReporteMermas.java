package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.repositorio.MermaAgrupada;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReporteMermas(
        LocalDate desde,
        LocalDate hasta,
        BigDecimal costoTotal,
        List<MermaAgrupada> filas,
        List<CostoMotivo> porMotivo
) {
}
