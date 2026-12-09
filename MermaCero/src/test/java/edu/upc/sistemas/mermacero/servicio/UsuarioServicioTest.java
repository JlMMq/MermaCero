package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.RolRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServicioTest {

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @Mock
    private RolRepositorio rolRepositorio;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServicio usuarioServicio;

    @Test
    void debeImpedirElIngresoCuandoElUsuarioEstaDesactivado() {
        Usuario desactivado = usuarioDePrueba("maria@mermacero.pe", "CAJERO");
        desactivado.setActivo(false);
        when(usuarioRepositorio.findByEmailIgnoreCase("maria@mermacero.pe")).thenReturn(Optional.of(desactivado));

        UserDetails detalles = new UsuarioDetailsService(usuarioRepositorio).loadUserByUsername("maria@mermacero.pe");

        assertThat(detalles.isEnabled()).isFalse();
    }

    @Test
    void debeRegistrarUnUsuarioConLaContrasenaCifrada() {
        when(rolRepositorio.findByNombre("CAJERO")).thenReturn(Optional.of(new Rol("CAJERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCase("maria@mermacero.pe")).thenReturn(false);
        when(passwordEncoder.encode("clave1234")).thenReturn("hash-cifrado");
        when(usuarioRepositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario registrado = usuarioServicio.registrar("María Quispe", "maria@mermacero.pe", "clave1234", "CAJERO", true);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepositorio).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertThat(guardado.getNombre()).isEqualTo("María Quispe");
        assertThat(guardado.getEmail()).isEqualTo("maria@mermacero.pe");
        assertThat(guardado.getPasswordHash()).isEqualTo("hash-cifrado");
        assertThat(guardado.getRol().getNombre()).isEqualTo("CAJERO");
        assertThat(guardado.isActivo()).isTrue();
        assertThat(registrado).isSameAs(guardado);
    }

    @Test
    void debeRegistrarUnUsuarioDesactivadoCuandoSeIndicaActivoFalso() {
        when(rolRepositorio.findByNombre("COCINERO")).thenReturn(Optional.of(new Rol("COCINERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCase("pedro@mermacero.pe")).thenReturn(false);
        when(passwordEncoder.encode("clave1234")).thenReturn("hash-cifrado");
        when(usuarioRepositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario registrado = usuarioServicio.registrar("Pedro Ramos", "pedro@mermacero.pe", "clave1234", "COCINERO", false);

        assertThat(registrado.isActivo()).isFalse();
    }

    @Test
    void debeRechazarElUsuarioCuandoNoSeIndicaLaContrasena() {
        assertThatThrownBy(() -> usuarioServicio.registrar("María Quispe", "maria@mermacero.pe", null, "CAJERO", true))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("La contraseña es obligatoria al crear un usuario.");
        assertThatThrownBy(() -> usuarioServicio.registrar("María Quispe", "maria@mermacero.pe", "  ", "CAJERO", true))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("La contraseña es obligatoria al crear un usuario.");

        verify(usuarioRepositorio, never()).save(any(Usuario.class));
    }

    @Test
    void debeRechazarElUsuarioCuandoElRolNoExiste() {
        when(rolRepositorio.findByNombre("GERENTE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioServicio.registrar("María Quispe", "maria@mermacero.pe", "clave1234", "GERENTE", true))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("No existe el rol GERENTE.");

        verify(usuarioRepositorio, never()).save(any(Usuario.class));
    }

    @Test
    void debeRechazarElUsuarioCuandoElEmailYaExiste() {
        when(rolRepositorio.findByNombre("CAJERO")).thenReturn(Optional.of(new Rol("CAJERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCase("maria@mermacero.pe")).thenReturn(true);

        assertThatThrownBy(() -> usuarioServicio.registrar("María Quispe", "maria@mermacero.pe", "clave1234", "CAJERO", true))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un usuario con el email maria@mermacero.pe.");

        verify(usuarioRepositorio, never()).save(any(Usuario.class));
    }

    @Test
    void debeActualizarElUsuarioSinCambiarLaContrasenaCuandoNoSeIndica() {
        Usuario usuario = usuarioDePrueba("maria@mermacero.pe", "CAJERO");
        when(usuarioRepositorio.findById(2L)).thenReturn(Optional.of(usuario));
        when(rolRepositorio.findByNombre("COCINERO")).thenReturn(Optional.of(new Rol("COCINERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot("maria.q@mermacero.pe", 2L)).thenReturn(false);

        Usuario actualizado = usuarioServicio.actualizar(
                2L, "María Quispe Rojas", "maria.q@mermacero.pe", null, "COCINERO", false, "admin@mermacero.pe");

        assertThat(actualizado.getNombre()).isEqualTo("María Quispe Rojas");
        assertThat(actualizado.getEmail()).isEqualTo("maria.q@mermacero.pe");
        assertThat(actualizado.getRol().getNombre()).isEqualTo("COCINERO");
        assertThat(actualizado.isActivo()).isFalse();
        assertThat(actualizado.getPasswordHash()).isEqualTo("hash-original");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void debeNoCambiarLaContrasenaCuandoLlegaEnBlanco() {
        Usuario usuario = usuarioDePrueba("maria@mermacero.pe", "CAJERO");
        when(usuarioRepositorio.findById(2L)).thenReturn(Optional.of(usuario));
        when(rolRepositorio.findByNombre("CAJERO")).thenReturn(Optional.of(new Rol("CAJERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot("maria@mermacero.pe", 2L)).thenReturn(false);

        Usuario actualizado = usuarioServicio.actualizar(
                2L, "María Quispe", "maria@mermacero.pe", "", "CAJERO", true, "admin@mermacero.pe");

        assertThat(actualizado.getPasswordHash()).isEqualTo("hash-original");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void debeCifrarLaNuevaContrasenaCuandoSeIndicaAlActualizar() {
        Usuario usuario = usuarioDePrueba("maria@mermacero.pe", "CAJERO");
        when(usuarioRepositorio.findById(2L)).thenReturn(Optional.of(usuario));
        when(rolRepositorio.findByNombre("CAJERO")).thenReturn(Optional.of(new Rol("CAJERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot("maria@mermacero.pe", 2L)).thenReturn(false);
        when(passwordEncoder.encode("nuevaClave99")).thenReturn("hash-nuevo");

        Usuario actualizado = usuarioServicio.actualizar(
                2L, "María Quispe", "maria@mermacero.pe", "nuevaClave99", "CAJERO", true, "admin@mermacero.pe");

        assertThat(actualizado.getPasswordHash()).isEqualTo("hash-nuevo");
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElUsuarioAActualizar() {
        when(usuarioRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioServicio.actualizar(
                99L, "María Quispe", "maria@mermacero.pe", null, "CAJERO", true, "admin@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un usuario con el ID 99.");
    }

    @Test
    void debeRechazarLaActualizacionCuandoElEmailLoUsaOtroUsuario() {
        Usuario usuario = usuarioDePrueba("maria@mermacero.pe", "CAJERO");
        when(usuarioRepositorio.findById(2L)).thenReturn(Optional.of(usuario));
        when(rolRepositorio.findByNombre("CAJERO")).thenReturn(Optional.of(new Rol("CAJERO")));
        when(usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot("pedro@mermacero.pe", 2L)).thenReturn(true);

        assertThatThrownBy(() -> usuarioServicio.actualizar(
                2L, "María Quispe", "pedro@mermacero.pe", null, "CAJERO", true, "admin@mermacero.pe"))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessage("Ya existe un usuario con el email pedro@mermacero.pe.");

        assertThat(usuario.getEmail()).isEqualTo("maria@mermacero.pe");
    }

    @Test
    void debeRechazarLaActualizacionCuandoElRolNoExiste() {
        Usuario usuario = usuarioDePrueba("maria@mermacero.pe", "CAJERO");
        when(usuarioRepositorio.findById(2L)).thenReturn(Optional.of(usuario));
        when(rolRepositorio.findByNombre("GERENTE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioServicio.actualizar(
                2L, "María Quispe", "maria@mermacero.pe", null, "GERENTE", true, "admin@mermacero.pe"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("No existe el rol GERENTE.");
    }

    @Test
    void debeRechazarQueElAdministradorSeDesactiveASiMismo() {
        Usuario administrador = usuarioDePrueba("admin@mermacero.pe", "ADMINISTRADOR");
        when(usuarioRepositorio.findById(1L)).thenReturn(Optional.of(administrador));

        assertThatThrownBy(() -> usuarioServicio.actualizar(
                1L, "Administrador", "admin@mermacero.pe", null, "ADMINISTRADOR", false, "ADMIN@mermacero.pe"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("No puedes desactivar tu propio usuario.");

        assertThat(administrador.isActivo()).isTrue();
    }

    @Test
    void debeRechazarQueElAdministradorSeCambieElRolASiMismo() {
        Usuario administrador = usuarioDePrueba("admin@mermacero.pe", "ADMINISTRADOR");
        when(usuarioRepositorio.findById(1L)).thenReturn(Optional.of(administrador));

        assertThatThrownBy(() -> usuarioServicio.actualizar(
                1L, "Administrador", "admin@mermacero.pe", null, "CAJERO", true, "admin@mermacero.pe"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("No puedes cambiar tu propio rol.");

        assertThat(administrador.getRol().getNombre()).isEqualTo("ADMINISTRADOR");
    }

    @Test
    void debePermitirQueElAdministradorEditeSusPropiosDatosSinCambiarRolNiEstado() {
        Usuario administrador = usuarioDePrueba("admin@mermacero.pe", "ADMINISTRADOR");
        when(usuarioRepositorio.findById(1L)).thenReturn(Optional.of(administrador));
        when(rolRepositorio.findByNombre("ADMINISTRADOR")).thenReturn(Optional.of(new Rol("ADMINISTRADOR")));
        when(usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot("admin@mermacero.pe", 1L)).thenReturn(false);

        Usuario actualizado = usuarioServicio.actualizar(
                1L, "Administrador General", "admin@mermacero.pe", null, "ADMINISTRADOR", true, "admin@mermacero.pe");

        assertThat(actualizado.getNombre()).isEqualTo("Administrador General");
        assertThat(actualizado.isActivo()).isTrue();
    }

    @Test
    void debeListarLosUsuariosOrdenadosPorNombre() {
        List<Usuario> usuarios = List.of(usuarioDePrueba("maria@mermacero.pe", "CAJERO"));
        when(usuarioRepositorio.findAll(Sort.by("nombre"))).thenReturn(usuarios);

        List<Usuario> resultado = usuarioServicio.listar();

        assertThat(resultado).isSameAs(usuarios);
    }

    private Usuario usuarioDePrueba(String email, String nombreRol) {
        return new Usuario("Usuario de prueba", email, "hash-original", new Rol(nombreRol));
    }
}
