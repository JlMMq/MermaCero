package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.repositorio.PlatoRepositorio;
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
class PlatoServicioTest {

    @Mock
    private PlatoRepositorio platoRepositorio;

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

    private Plato platoDePrueba() {
        return new Plato("Lomo saltado", "Platos de fondo", new BigDecimal("28.50"));
    }
}
