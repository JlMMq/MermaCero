package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Plato;

import java.math.BigDecimal;
import java.util.List;

public record CostoPlato(
        Plato plato,
        List<LineaCosto> lineas,
        BigDecimal costoEstimado,
        BigDecimal margen
) {

    public record LineaCosto(
            Insumo insumo,
            BigDecimal cantidad,
            BigDecimal subtotal
    ) {
    }
}
