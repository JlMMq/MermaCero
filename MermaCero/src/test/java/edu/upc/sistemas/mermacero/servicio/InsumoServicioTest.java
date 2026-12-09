package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.repositorio.InsumoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import edu.upc.sistemas.mermacero.repositorio.RecetaDetalleRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsumoServicioTest {

    @Mock
    private InsumoRepositorio insumoRepositorio;

    @Mock
    private LoteRepositorio loteRepositorio;

    @Mock
    private RecetaDetalleRepositorio recetaDetalleRepositorio;

    @InjectMocks
    private InsumoServicio insumoServicio;

    @Test
    void debeRegistrarUnInsumoCuandoElNombreNoExiste() {
        when(insumoRepositorio.existsByNombreIgnoreCase("Papa amarilla")).thenReturn(false);
        when(insumoRepositorio.save(any(Insumo.class))).thenAnswer(inv -> inv.getArgument(0));

        Insumo registrado = insumoServicio.registrar("Papa amarilla", UnidadMedida.KG, "Tubérculos", new BigDecimal("15"));

        ArgumentCaptor<Insumo> captor = ArgumentCaptor.forClass(Insumo.class);
        verify(insumoRepositorio).save(captor.capture());
        Insumo guardado = captor.getValue();
        assertThat(guardado.getNombre()).isEqualTo("Papa amarilla");
        assertThat(guardado.getUnidadMedida()).isEqualTo(UnidadMedida.KG);
        assertThat(guardado.getCategoria()).isEqualTo("Tubérculos");
        assertThat(guardado.getStockMinimo()).isEqualByComparingTo("15");
        assertThat(guardado.getStockActual()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(guardado.getCostoUnitario()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(registrado).isSameAs(guardado);
    }

    @Test
    void debeRechazarUnInsumoCuandoElNombreYaExiste() {
        when(insumoRepositorio.existsByNombreIgnoreCase("Papa amarilla")).thenReturn(true);

        assertThatThrownBy(() -> insumoServicio.registrar("Papa amarilla", UnidadMedida.KG, "Tubérculos", new BigDecimal("15")))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un insumo con el nombre Papa amarilla.");

        verify(insumoRepositorio, never()).save(any(Insumo.class));
    }

    @Test
    void debeListarLosInsumosOrdenadosPorNombre() {
        List<Insumo> insumos = List.of(insumoDePrueba());
        when(insumoRepositorio.findAll(Sort.by("nombre"))).thenReturn(insumos);

        List<Insumo> resultado = insumoServicio.listar();

        assertThat(resultado).isSameAs(insumos);
    }

    @Test
    void debeDevolverElInsumoCuandoExisteElID() {
        Insumo insumo = insumoDePrueba();
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(insumo));

        Insumo resultado = insumoServicio.buscarPorId(1L);

        assertThat(resultado).isSameAs(insumo);
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElInsumoBuscado() {
        when(insumoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> insumoServicio.buscarPorId(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un insumo con el ID 99.");
    }

    @Test
    void debeActualizarElInsumoCuandoElNombreNoEstaRepetido() {
        Insumo insumo = insumoDePrueba();
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(insumo));
        when(insumoRepositorio.existsByNombreIgnoreCaseAndIdNot("Papa blanca", 1L)).thenReturn(false);
        when(insumoRepositorio.save(any(Insumo.class))).thenAnswer(inv -> inv.getArgument(0));

        Insumo actualizado = insumoServicio.actualizar(1L, "Papa blanca", UnidadMedida.G, "Verduras", new BigDecimal("20"));

        assertThat(actualizado.getNombre()).isEqualTo("Papa blanca");
        assertThat(actualizado.getUnidadMedida()).isEqualTo(UnidadMedida.G);
        assertThat(actualizado.getCategoria()).isEqualTo("Verduras");
        assertThat(actualizado.getStockMinimo()).isEqualByComparingTo("20");
        verify(insumoRepositorio).save(insumo);
    }

    @Test
    void debeRechazarLaActualizacionCuandoElNombreYaExisteEnOtroInsumo() {
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(insumoDePrueba()));
        when(insumoRepositorio.existsByNombreIgnoreCaseAndIdNot("Arroz", 1L)).thenReturn(true);

        assertThatThrownBy(() -> insumoServicio.actualizar(1L, "Arroz", UnidadMedida.KG, "Cereales", new BigDecimal("10")))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un insumo con el nombre Arroz.");

        verify(insumoRepositorio, never()).save(any(Insumo.class));
    }

    @Test
    void debeLanzarExcepcionAlActualizarCuandoNoExisteElInsumo() {
        when(insumoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> insumoServicio.actualizar(99L, "Arroz", UnidadMedida.KG, "Cereales", new BigDecimal("10")))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un insumo con el ID 99.");

        verify(insumoRepositorio, never()).save(any(Insumo.class));
    }

    @Test
    void debeEliminarElInsumoCuandoNoTieneLotesNiRecetas() {
        Insumo insumo = insumoDePrueba();
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(insumo));
        when(loteRepositorio.existsByInsumoId(1L)).thenReturn(false);
        when(recetaDetalleRepositorio.existsByInsumoId(1L)).thenReturn(false);

        insumoServicio.eliminar(1L);

        verify(insumoRepositorio).delete(insumo);
    }

    @Test
    void debeRechazarLaEliminacionCuandoElInsumoTieneLotes() {
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(insumoDePrueba()));
        when(loteRepositorio.existsByInsumoId(1L)).thenReturn(true);

        assertThatThrownBy(() -> insumoServicio.eliminar(1L))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("No se puede eliminar el insumo porque tiene lotes registrados.");

        verify(insumoRepositorio, never()).delete(any(Insumo.class));
    }

    @Test
    void debeRechazarLaEliminacionCuandoElInsumoFormaParteDeUnaReceta() {
        when(insumoRepositorio.findById(1L)).thenReturn(Optional.of(insumoDePrueba()));
        when(loteRepositorio.existsByInsumoId(1L)).thenReturn(false);
        when(recetaDetalleRepositorio.existsByInsumoId(1L)).thenReturn(true);

        assertThatThrownBy(() -> insumoServicio.eliminar(1L))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("No se puede eliminar el insumo porque forma parte de una receta.");

        verify(insumoRepositorio, never()).delete(any(Insumo.class));
    }

    @Test
    void debeLanzarExcepcionAlEliminarCuandoNoExisteElInsumo() {
        when(insumoRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> insumoServicio.eliminar(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un insumo con el ID 99.");

        verify(insumoRepositorio, never()).delete(any(Insumo.class));
    }

    @Test
    void debeListarLosInsumosEnAlertaDeStock() {
        List<Insumo> alertas = List.of(insumoDePrueba());
        when(insumoRepositorio.findAlertasStock()).thenReturn(alertas);

        List<Insumo> resultado = insumoServicio.listarAlertasStock();

        assertThat(resultado).isSameAs(alertas);
    }

    private Insumo insumoDePrueba() {
        return new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", new BigDecimal("15"));
    }
}
