package edu.upc.sistemas.mermacero.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ItemCompra(
        Long insumoId,
        BigDecimal cantidad,
        BigDecimal costoUnitario,
        LocalDate fechaVencimiento
) {
}
