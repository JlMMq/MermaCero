package edu.upc.sistemas.mermacero.servicio;

import java.math.BigDecimal;

public record ItemReceta(
        Long insumoId,
        BigDecimal cantidad
) {
}
