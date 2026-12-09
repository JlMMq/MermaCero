package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.repositorio.ProveedorRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProveedorServicioTest {

    @Mock
    private ProveedorRepositorio proveedorRepositorio;

    @InjectMocks
    private ProveedorServicio proveedorServicio;

    @Test
    void debeRegistrarUnProveedorCuandoElRucNoExiste() {
        when(proveedorRepositorio.existsByRuc("20512345678")).thenReturn(false);
        when(proveedorRepositorio.save(any(Proveedor.class))).thenAnswer(inv -> inv.getArgument(0));

        Proveedor registrado = proveedorServicio.registrar(
                "20512345678", "Distribuidora Andina S.A.C.", "987654321", "ventas@andina.pe");

        ArgumentCaptor<Proveedor> captor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepositorio).save(captor.capture());
        Proveedor guardado = captor.getValue();
        assertThat(guardado.getRuc()).isEqualTo("20512345678");
        assertThat(guardado.getRazonSocial()).isEqualTo("Distribuidora Andina S.A.C.");
        assertThat(guardado.getTelefono()).isEqualTo("987654321");
        assertThat(guardado.getEmail()).isEqualTo("ventas@andina.pe");
        assertThat(registrado).isSameAs(guardado);
    }

    @Test
    void debeRechazarUnProveedorCuandoElRucYaExiste() {
        when(proveedorRepositorio.existsByRuc("20512345678")).thenReturn(true);

        assertThatThrownBy(() -> proveedorServicio.registrar("20512345678", "Distribuidora Andina S.A.C.", null, null))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un proveedor con el RUC 20512345678.");

        verify(proveedorRepositorio, never()).save(any(Proveedor.class));
    }

    @Test
    void debeListarLosProveedoresOrdenadosPorRazonSocial() {
        List<Proveedor> proveedores = List.of(new Proveedor("20512345678", "Distribuidora Andina S.A.C."));
        when(proveedorRepositorio.findAll(Sort.by("razonSocial"))).thenReturn(proveedores);

        List<Proveedor> resultado = proveedorServicio.listar();

        assertThat(resultado).isSameAs(proveedores);
    }
}
