package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.EstadoVenta;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.RecetaDetalle;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.modelo.Venta;
import edu.upc.sistemas.mermacero.repositorio.PlatoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import edu.upc.sistemas.mermacero.repositorio.VentaRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VentaServicioTest {

    @Mock
    private VentaRepositorio ventaRepositorio;

    @Mock
    private PlatoRepositorio platoRepositorio;

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @Mock
    private InventarioServicio inventarioServicio;

    @InjectMocks
    private VentaServicio ventaServicio;

    @Test
    void debeRechazarLaVentaCuandoNoTieneItems() {
        assertThatThrownBy(() -> ventaServicio.registrar(List.of(), "caja@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("La venta debe tener al menos un plato.");

        verify(ventaRepositorio, never()).save(any(Venta.class));
        verify(inventarioServicio, never()).descontarPorVenta(any(Venta.class));
    }

    @Test
    void debeRegistrarLaVentaConElPrecioDelMomentoYDescontarElInventario() {
        Plato lomo = platoConReceta("Lomo saltado", "28.50");
        Plato ceviche = platoConReceta("Ceviche", "35.00");
        when(usuarioRepositorio.findByEmailIgnoreCase("caja@mermacero.pe")).thenReturn(Optional.of(cajeroDePrueba()));
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(lomo));
        when(platoRepositorio.findById(2L)).thenReturn(Optional.of(ceviche));
        when(ventaRepositorio.save(any(Venta.class))).thenAnswer(inv -> inv.getArgument(0));
        LocalDateTime antes = LocalDateTime.now();

        Venta venta = ventaServicio.registrar(
                List.of(new ItemVenta(1L, 2), new ItemVenta(2L, 1)), "caja@mermacero.pe");

        ArgumentCaptor<Venta> captor = ArgumentCaptor.forClass(Venta.class);
        verify(ventaRepositorio).save(captor.capture());
        Venta guardada = captor.getValue();
        assertThat(guardada).isSameAs(venta);
        assertThat(guardada.getEstado()).isEqualTo(EstadoVenta.REGISTRADA);
        assertThat(guardada.getUsuario().getEmail()).isEqualTo("caja@mermacero.pe");
        assertThat(guardada.getFechaHora()).isAfterOrEqualTo(antes).isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(guardada.getDetalles()).hasSize(2);
        assertThat(guardada.getDetalles().get(0).getPrecioUnitario()).isEqualByComparingTo("28.50");
        assertThat(guardada.getDetalles().get(0).getCantidad()).isEqualTo(2);
        assertThat(guardada.getDetalles().get(1).getPrecioUnitario()).isEqualByComparingTo("35.00");
        assertThat(guardada.getTotal()).isEqualByComparingTo("92.00");
        assertThat(guardada.getTotal().scale()).isEqualTo(2);
        verify(inventarioServicio).descontarPorVenta(guardada);
    }

    @Test
    void debeRechazarLaVentaCuandoUnPlatoSeRepite() {
        List<ItemVenta> items = List.of(new ItemVenta(1L, 2), new ItemVenta(1L, 1));

        assertThatThrownBy(() -> ventaServicio.registrar(items, "caja@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El plato con el ID 1 está repetido en la venta.");

        verify(ventaRepositorio, never()).save(any(Venta.class));
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElUsuarioDelToken() {
        when(usuarioRepositorio.findByEmailIgnoreCase("fantasma@mermacero.pe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaServicio.registrar(List.of(new ItemVenta(1L, 1)), "fantasma@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un usuario con el email fantasma@mermacero.pe.");

        verify(ventaRepositorio, never()).save(any(Venta.class));
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElPlato() {
        when(usuarioRepositorio.findByEmailIgnoreCase("caja@mermacero.pe")).thenReturn(Optional.of(cajeroDePrueba()));
        when(platoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaServicio.registrar(List.of(new ItemVenta(99L, 1)), "caja@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un plato con el ID 99.");

        verify(ventaRepositorio, never()).save(any(Venta.class));
    }

    @Test
    void debeRechazarLaVentaCuandoElPlatoEstaInactivo() {
        Plato inactivo = platoConReceta("Lomo saltado", "28.50");
        inactivo.setActivo(false);
        when(usuarioRepositorio.findByEmailIgnoreCase("caja@mermacero.pe")).thenReturn(Optional.of(cajeroDePrueba()));
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(inactivo));

        assertThatThrownBy(() -> ventaServicio.registrar(List.of(new ItemVenta(1L, 1)), "caja@mermacero.pe"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El plato Lomo saltado no está activo.");

        verify(inventarioServicio, never()).descontarPorVenta(any(Venta.class));
        verify(ventaRepositorio, never()).save(any(Venta.class));
    }

    @Test
    void debeRechazarLaVentaCuandoElPlatoNoTieneReceta() {
        Plato sinReceta = new Plato("Ensalada", "Entradas", new BigDecimal("12.00"));
        when(usuarioRepositorio.findByEmailIgnoreCase("caja@mermacero.pe")).thenReturn(Optional.of(cajeroDePrueba()));
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(sinReceta));

        assertThatThrownBy(() -> ventaServicio.registrar(List.of(new ItemVenta(1L, 1)), "caja@mermacero.pe"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El plato Ensalada no tiene receta definida.");

        verify(inventarioServicio, never()).descontarPorVenta(any(Venta.class));
        verify(ventaRepositorio, never()).save(any(Venta.class));
    }

    @Test
    void debeRechazarLaVentaCuandoElTotalSuperaElMaximoPermitido() {
        Plato lomo = platoConReceta("Lomo saltado", "28.50");
        when(usuarioRepositorio.findByEmailIgnoreCase("caja@mermacero.pe")).thenReturn(Optional.of(cajeroDePrueba()));
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(lomo));

        assertThatThrownBy(() -> ventaServicio.registrar(List.of(new ItemVenta(1L, 2_000_000_000)), "caja@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El total de la venta no puede superar 99999999.99.");

        verify(inventarioServicio, never()).descontarPorVenta(any(Venta.class));
        verify(ventaRepositorio, never()).save(any(Venta.class));
    }

    @Test
    void debeRestituirElStockCuandoSeAnulaLaVenta() {
        Venta venta = ventaRegistradaDePrueba(LocalDateTime.now().minusHours(1));
        when(ventaRepositorio.buscarConDetallesPorId(5L)).thenReturn(Optional.of(venta));
        LocalDateTime antes = LocalDateTime.now();

        Venta anulada = ventaServicio.anular(5L, "El cliente se equivocó de plato");

        assertThat(anulada.getEstado()).isEqualTo(EstadoVenta.ANULADA);
        assertThat(anulada.getMotivoAnulacion()).isEqualTo("El cliente se equivocó de plato");
        assertThat(anulada.getFechaAnulacion()).isAfterOrEqualTo(antes).isBeforeOrEqualTo(LocalDateTime.now());
        verify(inventarioServicio).restituirPorAnulacion(venta);
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteLaVentaAAnular() {
        when(ventaRepositorio.buscarConDetallesPorId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaServicio.anular(99L, "Error de digitación"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe una venta con el ID 99.");

        verify(inventarioServicio, never()).restituirPorAnulacion(any(Venta.class));
    }

    @Test
    void debeRechazarLaAnulacionCuandoLaVentaYaEstaAnulada() {
        Venta venta = ventaRegistradaDePrueba(LocalDateTime.now().minusHours(1));
        venta.setEstado(EstadoVenta.ANULADA);
        when(ventaRepositorio.buscarConDetallesPorId(5L)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> ventaServicio.anular(5L, "Error de digitación"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("La venta 5 ya fue anulada.");

        verify(inventarioServicio, never()).restituirPorAnulacion(any(Venta.class));
    }

    @Test
    void debeRechazarLaAnulacionCuandoLaVentaEsDeUnDiaAnterior() {
        LocalDateTime ayer = LocalDate.now().minusDays(1).atTime(20, 0);
        Venta venta = ventaRegistradaDePrueba(ayer);
        when(ventaRepositorio.buscarConDetallesPorId(5L)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> ventaServicio.anular(5L, "Error de digitación"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("Solo se pueden anular ventas del día de hoy; la venta 5 es del "
                        + ayer.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ".");

        assertThat(venta.getEstado()).isEqualTo(EstadoVenta.REGISTRADA);
        assertThat(venta.getMotivoAnulacion()).isNull();
        verify(inventarioServicio, never()).restituirPorAnulacion(any(Venta.class));
    }

    @Test
    void debeListarLasVentasDeLaFechaIndicada() {
        LocalDate fecha = LocalDate.of(2026, 12, 8);
        List<Venta> ventas = List.of(new Venta(fecha.atTime(10, 30), cajeroDePrueba()));
        when(ventaRepositorio.buscarPorRangoDeFechaHora(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay()))
                .thenReturn(ventas);

        List<Venta> resultado = ventaServicio.listarPorFecha(fecha);

        assertThat(resultado).isSameAs(ventas);
    }

    @Test
    void debeListarLasVentasDeHoyCuandoNoSeIndicaLaFecha() {
        LocalDate hoy = LocalDate.now();
        List<Venta> ventas = List.of();
        when(ventaRepositorio.buscarPorRangoDeFechaHora(hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay()))
                .thenReturn(ventas);

        List<Venta> resultado = ventaServicio.listarPorFecha(null);

        assertThat(resultado).isSameAs(ventas);
    }

    private Venta ventaRegistradaDePrueba(LocalDateTime fechaHora) {
        Venta venta = new Venta(fechaHora, cajeroDePrueba());
        ReflectionTestUtils.setField(venta, "id", 5L);
        return venta;
    }

    private Usuario cajeroDePrueba() {
        return new Usuario("Cajero", "caja@mermacero.pe", "hash-de-prueba", new Rol("CAJERO"));
    }

    private Plato platoConReceta(String nombre, String precio) {
        Plato plato = new Plato(nombre, "Platos de fondo", new BigDecimal(precio));
        Insumo insumo = new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", BigDecimal.ONE);
        plato.agregarRecetaDetalle(new RecetaDetalle(insumo, new BigDecimal("0.300")));
        return plato;
    }
}
