package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.StockInsuficienteException;
import edu.upc.sistemas.mermacero.modelo.ConsumoLote;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.RecetaDetalle;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.modelo.Venta;
import edu.upc.sistemas.mermacero.modelo.VentaDetalle;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventarioServicioTest {

    @Mock
    private LoteRepositorio loteRepositorio;

    @InjectMocks
    private InventarioServicio inventarioServicio;

    @Test
    void debeDescontarPrimeroElLoteQueVenceAntes() {
        Insumo papa = insumoDePrueba(1L, "Papa amarilla", "13.000");
        Lote venceAntes = loteDePrueba(papa, "3.000", 5);
        Lote venceDespues = loteDePrueba(papa, "10.000", 20);
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(venceAntes, venceDespues));
        Venta venta = ventaDePrueba(detalleDePrueba(platoConInsumo(papa, "0.500"), 2));

        inventarioServicio.descontarPorVenta(venta);

        assertThat(venceAntes.getCantidadDisponible()).isEqualByComparingTo("2.000");
        assertThat(venceDespues.getCantidadDisponible()).isEqualByComparingTo("10.000");
        assertThat(papa.getStockActual()).isEqualByComparingTo("12.000");
        List<ConsumoLote> consumos = venta.getDetalles().get(0).getConsumos();
        assertThat(consumos).hasSize(1);
        assertThat(consumos.get(0).getLote()).isSameAs(venceAntes);
        assertThat(consumos.get(0).getCantidad()).isEqualByComparingTo("1.000");
        assertThat(consumos.get(0).getVentaDetalle()).isSameAs(venta.getDetalles().get(0));
    }

    @Test
    void debeRechazarLaVentaCuandoElStockEsInsuficiente() {
        Insumo papa = insumoDePrueba(1L, "Papa amarilla", "3.000");
        Lote lote = loteDePrueba(papa, "3.000", 5);
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class))).thenReturn(List.of(lote));
        Venta venta = ventaDePrueba(detalleDePrueba(platoConInsumo(papa, "1.000"), 5));

        assertThatThrownBy(() -> inventarioServicio.descontarPorVenta(venta))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessage("Stock insuficiente del insumo Papa amarilla: se requieren 5.000 KG y solo hay 3.000 KG disponibles.");

        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("3.000");
        assertThat(papa.getStockActual()).isEqualByComparingTo("3.000");
        assertThat(venta.getDetalles().get(0).getConsumos()).isEmpty();
    }

    @Test
    void debeConsumirDosLotesCuandoElPrimeroNoAlcanza() {
        Insumo papa = insumoDePrueba(1L, "Papa amarilla", "13.000");
        Lote primero = loteDePrueba(papa, "3.000", 5);
        Lote segundo = loteDePrueba(papa, "10.000", 20);
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class))).thenReturn(List.of(primero, segundo));
        Venta venta = ventaDePrueba(detalleDePrueba(platoConInsumo(papa, "2.000"), 2));

        inventarioServicio.descontarPorVenta(venta);

        assertThat(primero.getCantidadDisponible()).isEqualByComparingTo("0.000");
        assertThat(segundo.getCantidadDisponible()).isEqualByComparingTo("9.000");
        assertThat(papa.getStockActual()).isEqualByComparingTo("9.000");
        List<ConsumoLote> consumos = venta.getDetalles().get(0).getConsumos();
        assertThat(consumos).hasSize(2);
        assertThat(consumos.get(0).getLote()).isSameAs(primero);
        assertThat(consumos.get(0).getCantidad()).isEqualByComparingTo("3.000");
        assertThat(consumos.get(1).getLote()).isSameAs(segundo);
        assertThat(consumos.get(1).getCantidad()).isEqualByComparingTo("1.000");
    }

    @Test
    void debeSumarLoRequeridoPorDosPlatosQueComparteElMismoInsumo() {
        Insumo arroz = insumoDePrueba(1L, "Arroz", "3.000");
        Lote lote = loteDePrueba(arroz, "3.000", 10);
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class))).thenReturn(List.of(lote));
        Venta venta = ventaDePrueba(
                detalleDePrueba(platoConInsumo(arroz, "1.000"), 2),
                detalleDePrueba(platoConInsumo(arroz, "2.000"), 1));

        assertThatThrownBy(() -> inventarioServicio.descontarPorVenta(venta))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessage("Stock insuficiente del insumo Arroz: se requieren 4.000 KG y solo hay 3.000 KG disponibles.");

        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("3.000");
        assertThat(arroz.getStockActual()).isEqualByComparingTo("3.000");
    }

    @Test
    void debeDescontarElInsumoCompartidoEntreDosPlatosCuandoElStockAlcanza() {
        Insumo arroz = insumoDePrueba(1L, "Arroz", "13.000");
        Lote primero = loteDePrueba(arroz, "3.000", 10);
        Lote segundo = loteDePrueba(arroz, "10.000", 30);
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class))).thenReturn(List.of(primero, segundo));
        VentaDetalle primerDetalle = detalleDePrueba(platoConInsumo(arroz, "1.000"), 2);
        VentaDetalle segundoDetalle = detalleDePrueba(platoConInsumo(arroz, "2.000"), 1);
        Venta venta = ventaDePrueba(primerDetalle, segundoDetalle);

        inventarioServicio.descontarPorVenta(venta);

        assertThat(primero.getCantidadDisponible()).isEqualByComparingTo("0.000");
        assertThat(segundo.getCantidadDisponible()).isEqualByComparingTo("9.000");
        assertThat(arroz.getStockActual()).isEqualByComparingTo("9.000");
        assertThat(primerDetalle.getConsumos()).hasSize(1);
        assertThat(primerDetalle.getConsumos().get(0).getCantidad()).isEqualByComparingTo("2.000");
        assertThat(segundoDetalle.getConsumos()).hasSize(2);
        assertThat(segundoDetalle.getConsumos().get(0).getLote()).isSameAs(primero);
        assertThat(segundoDetalle.getConsumos().get(0).getCantidad()).isEqualByComparingTo("1.000");
        assertThat(segundoDetalle.getConsumos().get(1).getLote()).isSameAs(segundo);
        assertThat(segundoDetalle.getConsumos().get(1).getCantidad()).isEqualByComparingTo("1.000");
    }

    @Test
    void debeNoDescontarNingunInsumoCuandoAlgunoDeLosInsumosNoAlcanza() {
        Insumo arroz = insumoDePrueba(1L, "Arroz", "10.000");
        Insumo pollo = insumoDePrueba(2L, "Pollo", "0.500");
        Lote loteArroz = loteDePrueba(arroz, "10.000", 10);
        Lote lotePollo = loteDePrueba(pollo, "0.500", 3);
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class))).thenReturn(List.of(loteArroz));
        when(loteRepositorio.findDisponiblesFefo(eq(2L), any(LocalDate.class))).thenReturn(List.of(lotePollo));
        Plato plato = new Plato("Arroz con pollo", "Platos de fondo", new BigDecimal("20.00"));
        plato.agregarRecetaDetalle(new RecetaDetalle(arroz, new BigDecimal("0.300")));
        plato.agregarRecetaDetalle(new RecetaDetalle(pollo, new BigDecimal("0.400")));
        Venta venta = ventaDePrueba(detalleDePrueba(plato, 2));

        assertThatThrownBy(() -> inventarioServicio.descontarPorVenta(venta))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessage("Stock insuficiente del insumo Pollo: se requieren 0.800 KG y solo hay 0.500 KG disponibles.");

        assertThat(loteArroz.getCantidadDisponible()).isEqualByComparingTo("10.000");
        assertThat(lotePollo.getCantidadDisponible()).isEqualByComparingTo("0.500");
        assertThat(arroz.getStockActual()).isEqualByComparingTo("10.000");
        assertThat(venta.getDetalles().get(0).getConsumos()).isEmpty();
    }

    @Test
    void debeRechazarLaVentaCuandoElInsumoNoTieneLotesDisponibles() {
        Insumo papa = insumoDePrueba(1L, "Papa amarilla", "5.000");
        when(loteRepositorio.findDisponiblesFefo(eq(1L), any(LocalDate.class))).thenReturn(List.of());
        Venta venta = ventaDePrueba(detalleDePrueba(platoConInsumo(papa, "1.000"), 1));

        assertThatThrownBy(() -> inventarioServicio.descontarPorVenta(venta))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessage("Stock insuficiente del insumo Papa amarilla: se requieren 1.000 KG y solo hay 0.000 KG disponibles.");

        assertThat(papa.getStockActual()).isEqualByComparingTo("5.000");
    }

    @Test
    void debeRestituirElStockDeLosLotesYDeLosInsumosCuandoSeAnulaLaVenta() {
        Insumo arroz = insumoDePrueba(1L, "Arroz", "9.000");
        Insumo pollo = insumoDePrueba(2L, "Pollo", "1.000");
        Lote loteArroz = loteDePrueba(arroz, "10.000", 10);
        loteArroz.setCantidadDisponible(new BigDecimal("6.000"));
        Lote segundoLoteArroz = loteDePrueba(arroz, "10.000", 20);
        segundoLoteArroz.setCantidadDisponible(new BigDecimal("3.000"));
        Lote lotePollo = loteDePrueba(pollo, "2.000", 5);
        lotePollo.setCantidadDisponible(new BigDecimal("1.000"));
        VentaDetalle detalle = detalleDePrueba(platoConInsumo(arroz, "1.000"), 1);
        detalle.agregarConsumo(new ConsumoLote(loteArroz, new BigDecimal("1.000")));
        detalle.agregarConsumo(new ConsumoLote(segundoLoteArroz, new BigDecimal("2.000")));
        VentaDetalle otroDetalle = detalleDePrueba(platoConInsumo(pollo, "1.000"), 1);
        otroDetalle.agregarConsumo(new ConsumoLote(lotePollo, new BigDecimal("1.000")));
        Venta venta = ventaDePrueba(detalle, otroDetalle);

        inventarioServicio.restituirPorAnulacion(venta);

        assertThat(loteArroz.getCantidadDisponible()).isEqualByComparingTo("7.000");
        assertThat(segundoLoteArroz.getCantidadDisponible()).isEqualByComparingTo("5.000");
        assertThat(lotePollo.getCantidadDisponible()).isEqualByComparingTo("2.000");
        assertThat(arroz.getStockActual()).isEqualByComparingTo("12.000");
        assertThat(pollo.getStockActual()).isEqualByComparingTo("2.000");
    }

    @Test
    void debeNoCambiarNingunStockCuandoLaVentaNoTieneConsumos() {
        Insumo arroz = insumoDePrueba(1L, "Arroz", "9.000");
        Venta venta = ventaDePrueba(detalleDePrueba(platoConInsumo(arroz, "1.000"), 1));

        inventarioServicio.restituirPorAnulacion(venta);

        assertThat(arroz.getStockActual()).isEqualByComparingTo("9.000");
    }

    private Insumo insumoDePrueba(Long id, String nombre, String stockActual) {
        Insumo insumo = new Insumo(nombre, UnidadMedida.KG, "Varios", BigDecimal.ONE);
        ReflectionTestUtils.setField(insumo, "id", id);
        insumo.setStockActual(new BigDecimal(stockActual));
        return insumo;
    }

    private Lote loteDePrueba(Insumo insumo, String cantidad, int diasParaVencer) {
        return new Lote(insumo, new BigDecimal(cantidad), new BigDecimal("2.0000"), LocalDate.now().plusDays(diasParaVencer));
    }

    private Plato platoConInsumo(Insumo insumo, String cantidadPorPorcion) {
        Plato plato = new Plato("Plato de " + insumo.getNombre(), "Platos de fondo", new BigDecimal("20.00"));
        plato.agregarRecetaDetalle(new RecetaDetalle(insumo, new BigDecimal(cantidadPorPorcion)));
        return plato;
    }

    private VentaDetalle detalleDePrueba(Plato plato, int cantidad) {
        return new VentaDetalle(plato, cantidad, plato.getPrecioVenta());
    }

    private Venta ventaDePrueba(VentaDetalle... detalles) {
        Usuario cajero = new Usuario("Cajero", "caja@mermacero.pe", "hash-de-prueba", new Rol("CAJERO"));
        Venta venta = new Venta(LocalDateTime.now(), cajero);
        for (VentaDetalle detalle : detalles) {
            venta.agregarDetalle(detalle);
        }
        return venta;
    }
}
