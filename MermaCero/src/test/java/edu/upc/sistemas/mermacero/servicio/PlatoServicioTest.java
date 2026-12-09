package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.RecetaDetalle;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.repositorio.InsumoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.PlatoRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatoServicioTest {

    @Mock
    private PlatoRepositorio platoRepositorio;

    @Mock
    private InsumoRepositorio insumoRepositorio;

    @InjectMocks
    private PlatoServicio platoServicio;

    @Test
    void debeRechazarElPlatoCuandoElPrecioEsCeroONegativo() {
        assertThatThrownBy(() -> platoServicio.registrar("Lomo saltado", "Platos de fondo", BigDecimal.ZERO))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El precio de venta debe ser mayor que 0.");
        assertThatThrownBy(() -> platoServicio.registrar("Lomo saltado", "Platos de fondo", new BigDecimal("-5")))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El precio de venta debe ser mayor que 0.");

        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeRegistrarUnPlatoCuandoElNombreNoExiste() {
        when(platoRepositorio.existsByNombreIgnoreCase("Lomo saltado")).thenReturn(false);
        when(platoRepositorio.save(any(Plato.class))).thenAnswer(inv -> inv.getArgument(0));

        Plato registrado = platoServicio.registrar("Lomo saltado", "Platos de fondo", new BigDecimal("28.50"));

        ArgumentCaptor<Plato> captor = ArgumentCaptor.forClass(Plato.class);
        verify(platoRepositorio).save(captor.capture());
        Plato guardado = captor.getValue();
        assertThat(guardado.getNombre()).isEqualTo("Lomo saltado");
        assertThat(guardado.getCategoria()).isEqualTo("Platos de fondo");
        assertThat(guardado.getPrecioVenta()).isEqualByComparingTo("28.50");
        assertThat(guardado.isActivo()).isTrue();
        assertThat(registrado).isSameAs(guardado);
    }

    @Test
    void debeRechazarUnPlatoCuandoElNombreYaExiste() {
        when(platoRepositorio.existsByNombreIgnoreCase("Lomo saltado")).thenReturn(true);

        assertThatThrownBy(() -> platoServicio.registrar("Lomo saltado", "Platos de fondo", new BigDecimal("28.50")))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un plato con el nombre Lomo saltado.");

        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeListarLosPlatosOrdenadosPorNombre() {
        List<Plato> platos = List.of(platoDePrueba());
        when(platoRepositorio.findAll(Sort.by("nombre"))).thenReturn(platos);

        List<Plato> resultado = platoServicio.listar();

        assertThat(resultado).isSameAs(platos);
    }

    @Test
    void debeDevolverElPlatoCuandoExisteElID() {
        Plato plato = platoDePrueba();
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(plato));

        Plato resultado = platoServicio.buscarPorId(1L);

        assertThat(resultado).isSameAs(plato);
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElPlatoBuscado() {
        when(platoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platoServicio.buscarPorId(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un plato con el ID 99.");
    }

    @Test
    void debeActualizarElPlatoCuandoLosDatosSonValidos() {
        Plato plato = platoDePrueba();
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(plato));
        when(platoRepositorio.existsByNombreIgnoreCaseAndIdNot("Lomo fino", 1L)).thenReturn(false);
        when(platoRepositorio.save(any(Plato.class))).thenAnswer(inv -> inv.getArgument(0));

        Plato actualizado = platoServicio.actualizar(1L, "Lomo fino", "Especiales", new BigDecimal("32"));

        assertThat(actualizado.getNombre()).isEqualTo("Lomo fino");
        assertThat(actualizado.getCategoria()).isEqualTo("Especiales");
        assertThat(actualizado.getPrecioVenta()).isEqualByComparingTo("32");
        verify(platoRepositorio).save(plato);
    }

    @Test
    void debeRechazarLaActualizacionCuandoElNombreYaExisteEnOtroPlato() {
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(platoDePrueba()));
        when(platoRepositorio.existsByNombreIgnoreCaseAndIdNot("Ceviche", 1L)).thenReturn(true);

        assertThatThrownBy(() -> platoServicio.actualizar(1L, "Ceviche", "Entradas", new BigDecimal("30")))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un plato con el nombre Ceviche.");

        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeRechazarLaActualizacionCuandoElPrecioEsCeroONegativo() {
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(platoDePrueba()));

        assertThatThrownBy(() -> platoServicio.actualizar(1L, "Lomo saltado", "Platos de fondo", BigDecimal.ZERO))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El precio de venta debe ser mayor que 0.");

        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeLanzarExcepcionAlActualizarCuandoNoExisteElPlato() {
        when(platoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platoServicio.actualizar(99L, "Lomo saltado", "Platos de fondo", new BigDecimal("28")))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un plato con el ID 99.");

        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeCalcularElCostoEstimadoYElMargenDelPlato() {
        Plato plato = new Plato("Lomo saltado", "Platos de fondo", new BigDecimal("30.00"));
        plato.agregarRecetaDetalle(new RecetaDetalle(insumoConCosto("Cebolla", "3.0000"), new BigDecimal("0.335")));
        plato.agregarRecetaDetalle(new RecetaDetalle(insumoConCosto("Lomo", "12.0000"), new BigDecimal("0.250")));

        CostoPlato costo = platoServicio.calcularCosto(plato);

        assertThat(costo.costoEstimado()).isEqualByComparingTo("4.01");
        assertThat(costo.costoEstimado().scale()).isEqualTo(2);
        assertThat(costo.margen()).isEqualByComparingTo("86.65");
        assertThat(costo.margen().scale()).isEqualTo(2);
        assertThat(costo.lineas()).hasSize(2);
        assertThat(costo.lineas().get(0).subtotal()).isEqualByComparingTo("1.01");
        assertThat(costo.lineas().get(1).subtotal()).isEqualByComparingTo("3.00");
    }

    @Test
    void debeDevolverCostoCeroYMargenNuloCuandoElPlatoNoTieneReceta() {
        CostoPlato costo = platoServicio.calcularCosto(platoDePrueba());

        assertThat(costo.costoEstimado()).isEqualByComparingTo("0.00");
        assertThat(costo.margen()).isNull();
        assertThat(costo.lineas()).isEmpty();
    }

    @Test
    void debeCalcularElCostoDelPlatoBuscadoPorId() {
        Plato plato = platoDePrueba();
        plato.agregarRecetaDetalle(new RecetaDetalle(insumoConCosto("Cebolla", "2.0000"), new BigDecimal("1.000")));
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(plato));

        CostoPlato costo = platoServicio.calcularCosto(1L);

        assertThat(costo.plato()).isSameAs(plato);
        assertThat(costo.costoEstimado()).isEqualByComparingTo("2.00");
    }

    @Test
    void debeLanzarExcepcionAlCalcularElCostoCuandoNoExisteElPlato() {
        when(platoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platoServicio.calcularCosto(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un plato con el ID 99.");
    }

    @Test
    void debeDefinirLaRecetaReemplazandoLaAnteriorCuandoLosDatosSonValidos() {
        Plato plato = platoDePrueba();
        plato.agregarRecetaDetalle(new RecetaDetalle(insumoConCosto("Arroz", "4.0000"), new BigDecimal("0.500")));
        Insumo cebolla = insumoConCosto("Cebolla", "3.0000");
        Insumo lomo = insumoConCosto("Lomo", "12.0000");
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(plato));
        when(insumoRepositorio.findById(10L)).thenReturn(Optional.of(cebolla));
        when(insumoRepositorio.findById(11L)).thenReturn(Optional.of(lomo));
        when(platoRepositorio.save(any(Plato.class))).thenAnswer(inv -> inv.getArgument(0));

        CostoPlato costo = platoServicio.definirReceta(1L, List.of(
                new ItemReceta(10L, new BigDecimal("0.300")),
                new ItemReceta(11L, new BigDecimal("0.250"))));

        InOrder orden = inOrder(platoRepositorio);
        orden.verify(platoRepositorio).flush();
        ArgumentCaptor<Plato> captor = ArgumentCaptor.forClass(Plato.class);
        orden.verify(platoRepositorio).save(captor.capture());
        Plato guardado = captor.getValue();
        assertThat(guardado.getReceta()).hasSize(2);
        assertThat(guardado.getReceta()).extracting(RecetaDetalle::getInsumo).containsExactly(cebolla, lomo);
        assertThat(guardado.getReceta()).allSatisfy(detalle -> assertThat(detalle.getPlato()).isSameAs(guardado));
        assertThat(costo.costoEstimado()).isEqualByComparingTo("3.90");
    }

    @Test
    void debeRechazarLaRecetaCuandoRepiteUnInsumo() {
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(platoDePrueba()));

        assertThatThrownBy(() -> platoServicio.definirReceta(1L, List.of(
                new ItemReceta(10L, new BigDecimal("0.300")),
                new ItemReceta(10L, new BigDecimal("0.100")))))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El insumo con el ID 10 está repetido en la receta.");

        verify(platoRepositorio, never()).flush();
        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeRechazarLaRecetaCuandoNoExisteUnInsumo() {
        Plato plato = platoDePrueba();
        plato.agregarRecetaDetalle(new RecetaDetalle(insumoConCosto("Arroz", "4.0000"), new BigDecimal("0.500")));
        when(platoRepositorio.findById(1L)).thenReturn(Optional.of(plato));
        when(insumoRepositorio.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platoServicio.definirReceta(1L, List.of(new ItemReceta(10L, new BigDecimal("0.300")))))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un insumo con el ID 10.");

        assertThat(plato.getReceta()).hasSize(1);
        verify(platoRepositorio, never()).flush();
        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    @Test
    void debeLanzarExcepcionAlDefinirLaRecetaCuandoNoExisteElPlato() {
        when(platoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platoServicio.definirReceta(99L, List.of(new ItemReceta(10L, new BigDecimal("0.300")))))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un plato con el ID 99.");

        verify(platoRepositorio, never()).save(any(Plato.class));
    }

    private Insumo insumoConCosto(String nombre, String costoUnitario) {
        Insumo insumo = new Insumo(nombre, UnidadMedida.KG, "Varios", BigDecimal.ONE);
        insumo.setCostoUnitario(new BigDecimal(costoUnitario));
        return insumo;
    }

    private Plato platoDePrueba() {
        return new Plato("Lomo saltado", "Platos de fondo", new BigDecimal("28.50"));
    }
}
