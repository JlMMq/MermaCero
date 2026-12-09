package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.modelo.MotivoMerma;

import java.math.BigDecimal;

public record CostoMotivo(
        MotivoMerma motivo,
        BigDecimal costo
) {
}
