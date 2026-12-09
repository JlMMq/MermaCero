package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.api.dto.AuthResponse;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServicioTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServicio authServicio;

    @Test
    void debeGenerarElTokenCuandoLasCredencialesSonValidas() {
        when(usuarioRepositorio.findByEmailIgnoreCase("admin@mermacero.pe")).thenReturn(Optional.of(usuarioDePrueba()));
        when(jwtService.generarToken("admin@mermacero.pe", "ADMINISTRADOR")).thenReturn("token-de-prueba");

        AuthResponse respuesta = authServicio.iniciarSesion("admin@mermacero.pe", "admin123");

        assertThat(respuesta.token()).isEqualTo("token-de-prueba");
        assertThat(respuesta.tipo()).isEqualTo("Bearer");
        assertThat(respuesta.email()).isEqualTo("admin@mermacero.pe");
        assertThat(respuesta.nombre()).isEqualTo("Administrador");
        assertThat(respuesta.rol()).isEqualTo("ADMINISTRADOR");
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void debeLanzarExcepcionCuandoLaContrasenaEsIncorrecta() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Credenciales incorrectas."));

        assertThatThrownBy(() -> authServicio.iniciarSesion("admin@mermacero.pe", "incorrecta"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciales incorrectas.");

        verify(usuarioRepositorio, never()).findByEmailIgnoreCase(any());
        verify(jwtService, never()).generarToken(any(), any());
    }

    private Usuario usuarioDePrueba() {
        return new Usuario("Administrador", "admin@mermacero.pe", "hash-de-prueba", new Rol("ADMINISTRADOR"));
    }
}
