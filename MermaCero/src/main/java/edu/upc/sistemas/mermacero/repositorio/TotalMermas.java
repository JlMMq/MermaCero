package edu.upc.sistemas.mermacero.repositorio;

import java.math.BigDecimal;

public record TotalMermas(
        BigDecimal costo,
        Long cantidad
) {
}
