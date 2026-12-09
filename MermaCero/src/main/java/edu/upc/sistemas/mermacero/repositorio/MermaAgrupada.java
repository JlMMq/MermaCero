package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;

import java.math.BigDecimal;

public record MermaAgrupada(
        Long insumoId,
        String insumoNombre,
        UnidadMedida unidadMedida,
        MotivoMerma motivo,
        BigDecimal cantidad,
        BigDecimal costo
) {
}
