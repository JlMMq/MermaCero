package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.StockInsuficienteException;
import edu.upc.sistemas.mermacero.modelo.ConsumoLote;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.RecetaDetalle;
import edu.upc.sistemas.mermacero.modelo.Venta;
import edu.upc.sistemas.mermacero.modelo.VentaDetalle;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InventarioServicio {

    private final LoteRepositorio loteRepositorio;

    public InventarioServicio(LoteRepositorio loteRepositorio) {
        this.loteRepositorio = loteRepositorio;
    }

    @Transactional
    public void descontarPorVenta(Venta venta) {
        Map<Insumo, BigDecimal> requeridos = calcularRequeridos(venta);
        Map<Insumo, List<Lote>> lotes = cargarLotesSuficientes(requeridos);
        for (VentaDetalle detalle : venta.getDetalles()) {
            for (RecetaDetalle linea : detalle.getPlato().getReceta()) {
                BigDecimal necesario = linea.getCantidad().multiply(BigDecimal.valueOf(detalle.getCantidad()));
                consumir(detalle, lotes.get(linea.getInsumo()), necesario);
            }
        }
        requeridos.forEach((insumo, cantidad) -> insumo.setStockActual(insumo.getStockActual().subtract(cantidad)));
    }

    @Transactional
    public void restituirPorAnulacion(Venta venta) {
        for (VentaDetalle detalle : venta.getDetalles()) {
            for (ConsumoLote consumo : detalle.getConsumos()) {
                Lote lote = consumo.getLote();
                lote.setCantidadDisponible(lote.getCantidadDisponible().add(consumo.getCantidad()));
                Insumo insumo = lote.getInsumo();
                insumo.setStockActual(insumo.getStockActual().add(consumo.getCantidad()));
            }
        }
    }

    private Map<Insumo, BigDecimal> calcularRequeridos(Venta venta) {
        Map<Insumo, BigDecimal> requeridos = new LinkedHashMap<>();
        for (VentaDetalle detalle : venta.getDetalles()) {
            for (RecetaDetalle linea : detalle.getPlato().getReceta()) {
                BigDecimal cantidad = linea.getCantidad().multiply(BigDecimal.valueOf(detalle.getCantidad()));
                requeridos.merge(linea.getInsumo(), cantidad, BigDecimal::add);
            }
        }
        return requeridos;
    }

    private Map<Insumo, List<Lote>> cargarLotesSuficientes(Map<Insumo, BigDecimal> requeridos) {
        Map<Insumo, List<Lote>> lotes = new LinkedHashMap<>();
        for (Map.Entry<Insumo, BigDecimal> requerido : requeridos.entrySet()) {
            Insumo insumo = requerido.getKey();
            List<Lote> disponibles = loteRepositorio.findDisponiblesFefo(insumo.getId(), LocalDate.now());
            BigDecimal disponible = disponibles.stream()
                    .map(Lote::getCantidadDisponible)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (disponible.compareTo(requerido.getValue()) < 0) {
                throw new StockInsuficienteException(
                        "Stock insuficiente del insumo " + insumo.getNombre()
                                + ": se requieren " + formatear(requerido.getValue()) + " " + insumo.getUnidadMedida()
                                + " y solo hay " + formatear(disponible) + " " + insumo.getUnidadMedida()
                                + " disponibles.");
            }
            lotes.put(insumo, disponibles);
        }
        return lotes;
    }

    private void consumir(VentaDetalle detalle, List<Lote> lotes, BigDecimal necesario) {
        BigDecimal pendiente = necesario;
        for (Lote lote : lotes) {
            if (pendiente.signum() == 0) {
                return;
            }
            BigDecimal tomado = lote.getCantidadDisponible().min(pendiente);
            if (tomado.signum() > 0) {
                lote.setCantidadDisponible(lote.getCantidadDisponible().subtract(tomado));
                detalle.agregarConsumo(new ConsumoLote(lote, tomado));
                pendiente = pendiente.subtract(tomado);
            }
        }
    }

    private String formatear(BigDecimal cantidad) {
        return cantidad.setScale(3, RoundingMode.HALF_UP).toPlainString();
    }
}
