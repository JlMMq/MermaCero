package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Compra;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.CompraRepositorio;
import edu.upc.sistemas.mermacero.repositorio.InsumoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.ProveedorRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompraServicioTest {

    @Mock
    private CompraRepositorio compraRepositorio;

    @Mock
    private ProveedorRepositorio proveedorRepositorio;

    @Mock
    private InsumoRepositorio insumoRepositorio;

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @InjectMocks
    private CompraServicio compraServicio;

    @Test
    void debeRechazarLaCompraCuandoElLoteYaVencio() {
        List<ItemCompra> items = List.of(
                new ItemCompra(1L, new BigDecimal("5"), new BigDecimal("3.5"), LocalDate.now().minusDays(1)));

        assertThatThrownBy(() -> compraServicio.registrar(1L, LocalDate.now(), items, "admin@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El lote del insumo con el ID 1 ya está vencido.");

        verify(compraRepositorio, never()).save(any(Compra.class));
    }

    @Test
    void debeCrearElLoteSumarElStockYActualizarElCostoDelInsumo() {
        Insumo papa = insumoConStock("Papa amarilla", "10.000", "2.0000");
        prepararProveedorYUsuario();
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(papa));
        when(compraRepositorio.save(any(Compra.class))).thenAnswer(inv -> inv.getArgument(0));
        LocalDate vencimiento = LocalDate.now().plusDays(30);

        compraServicio.registrar(1L, LocalDate.now(), List.of(
                new ItemCompra(1L, new BigDecimal("5.000"), new BigDecimal("3.5000"), vencimiento)),
                "admin@mermacero.pe");

        ArgumentCaptor<Compra> captor = ArgumentCaptor.forClass(Compra.class);
        verify(compraRepositorio).save(captor.capture());
        Compra guardada = captor.getValue();
        assertThat(guardada.getLotes()).hasSize(1);
        Lote lote = guardada.getLotes().get(0);
        assertThat(lote.getInsumo()).isSameAs(papa);
        assertThat(lote.getCompra()).isSameAs(guardada);
        assertThat(lote.getCantidadInicial()).isEqualByComparingTo("5.000");
        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("5.000");
        assertThat(lote.getCostoUnitario()).isEqualByComparingTo("3.5000");
        assertThat(lote.getFechaVencimiento()).isEqualTo(vencimiento);
        assertThat(papa.getStockActual()).isEqualByComparingTo("15.000");
        assertThat(papa.getCostoUnitario()).isEqualByComparingTo("3.5000");
        assertThat(guardada.getTotal()).isEqualByComparingTo("17.50");
        assertThat(guardada.getProveedor().getRazonSocial()).isEqualTo("Distribuidora Andina S.A.C.");
        assertThat(guardada.getUsuario().getEmail()).isEqualTo("admin@mermacero.pe");
    }

    @Test
    void debeSumarTodosLosLotesDelMismoInsumoYUsarElCostoDelUltimo() {
        Insumo papa = insumoConStock("Papa amarilla", "0.000", "0.0000");
        prepararProveedorYUsuario();
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(papa));
        when(compraRepositorio.save(any(Compra.class))).thenAnswer(inv -> inv.getArgument(0));

        Compra compra = compraServicio.registrar(1L, LocalDate.now(), List.of(
                new ItemCompra(1L, new BigDecimal("10.000"), new BigDecimal("3.0000"), LocalDate.now().plusDays(10)),
                new ItemCompra(1L, new BigDecimal("4.000"), new BigDecimal("4.0000"), LocalDate.now().plusDays(20))),
                "admin@mermacero.pe");

        assertThat(compra.getLotes()).hasSize(2);
        assertThat(papa.getStockActual()).isEqualByComparingTo("14.000");
        assertThat(papa.getCostoUnitario()).isEqualByComparingTo("4.0000");
        assertThat(compra.getTotal()).isEqualByComparingTo("46.00");
    }

    @Test
    void debeRedondearElTotalDeLaCompraADosDecimalesHalfUp() {
        Insumo cebolla = insumoConStock("Cebolla", "0.000", "0.0000");
        prepararProveedorYUsuario();
        when(insumoRepositorio.findById(2L)).thenReturn(Optional.of(cebolla));
        when(compraRepositorio.save(any(Compra.class))).thenAnswer(inv -> inv.getArgument(0));

        Compra compra = compraServicio.registrar(1L, LocalDate.now(), List.of(
                new ItemCompra(2L, new BigDecimal("0.335"), new BigDecimal("3.0000"), LocalDate.now().plusDays(5))),
                "admin@mermacero.pe");

        assertThat(compra.getTotal()).isEqualByComparingTo("1.01");
        assertThat(compra.getTotal().scale()).isEqualTo(2);
    }

    @Test
    void debeRechazarLaCompraCuandoLaFechaEsFutura() {
        List<ItemCompra> items = List.of(
                new ItemCompra(1L, new BigDecimal("5"), new BigDecimal("3.5"), LocalDate.now().plusDays(30)));

        assertThatThrownBy(() -> compraServicio.registrar(1L, LocalDate.now().plusDays(1), items, "admin@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("La fecha de la compra no puede ser futura.");

        verify(compraRepositorio, never()).save(any(Compra.class));
    }

    @Test
    void debeRechazarLaCompraCuandoElTotalSuperaElMaximoPermitido() {
        List<ItemCompra> items = List.of(
                new ItemCompra(1L, new BigDecimal("200000000"), new BigDecimal("1"), LocalDate.now().plusDays(30)));

        assertThatThrownBy(() -> compraServicio.registrar(1L, LocalDate.now(), items, "admin@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El total de la compra no puede superar 99999999.99.");

        verify(compraRepositorio, never()).save(any(Compra.class));
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElProveedor() {
        when(proveedorRepositorio.findById(99L)).thenReturn(Optional.empty());
        List<ItemCompra> items = List.of(
                new ItemCompra(1L, new BigDecimal("5"), new BigDecimal("3.5"), LocalDate.now().plusDays(30)));

        assertThatThrownBy(() -> compraServicio.registrar(99L, LocalDate.now(), items, "admin@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un proveedor con el ID 99.");

        verify(compraRepositorio, never()).save(any(Compra.class));
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElUsuarioDelToken() {
        when(proveedorRepositorio.findById(1L)).thenReturn(Optional.of(proveedorDePrueba()));
        when(usuarioRepositorio.findByEmailIgnoreCase("fantasma@mermacero.pe")).thenReturn(Optional.empty());
        List<ItemCompra> items = List.of(
                new ItemCompra(1L, new BigDecimal("5"), new BigDecimal("3.5"), LocalDate.now().plusDays(30)));

        assertThatThrownBy(() -> compraServicio.registrar(1L, LocalDate.now(), items, "fantasma@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un usuario con el email fantasma@mermacero.pe.");

        verify(compraRepositorio, never()).save(any(Compra.class));
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteUnInsumoDeLaCompra() {
        prepararProveedorYUsuario();
        when(insumoRepositorio.findById(7L)).thenReturn(Optional.empty());
        List<ItemCompra> items = List.of(
                new ItemCompra(7L, new BigDecimal("5"), new BigDecimal("3.5"), LocalDate.now().plusDays(30)));

        assertThatThrownBy(() -> compraServicio.registrar(1L, LocalDate.now(), items, "admin@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un insumo con el ID 7.");

        verify(compraRepositorio, never()).save(any(Compra.class));
    }

    private void prepararProveedorYUsuario() {
        when(proveedorRepositorio.findById(1L)).thenReturn(Optional.of(proveedorDePrueba()));
        when(usuarioRepositorio.findByEmailIgnoreCase("admin@mermacero.pe")).thenReturn(Optional.of(usuarioDePrueba()));
    }

    private Proveedor proveedorDePrueba() {
        return new Proveedor("20512345678", "Distribuidora Andina S.A.C.");
    }

    private Usuario usuarioDePrueba() {
        return new Usuario("Administrador", "admin@mermacero.pe", "hash-de-prueba", new Rol("ADMINISTRADOR"));
    }

    private Insumo insumoConStock(String nombre, String stockActual, String costoUnitario) {
        Insumo insumo = new Insumo(nombre, UnidadMedida.KG, "Varios", BigDecimal.ONE);
        insumo.setStockActual(new BigDecimal(stockActual));
        insumo.setCostoUnitario(new BigDecimal(costoUnitario));
        return insumo;
    }
}
