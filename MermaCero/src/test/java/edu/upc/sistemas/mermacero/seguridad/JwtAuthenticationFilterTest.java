package edu.upc.sistemas.mermacero.seguridad;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private final JwtService jwtService = mock(JwtService.class);
    private final UsuarioDetailsService usuarioDetailsService = mock(UsuarioDetailsService.class);
    private final FilterChain cadena = mock(FilterChain.class);
    private final JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwtService, usuarioDetailsService);

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void debeContinuarSinAutenticarCuandoNoHayCabeceraAuthorization() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest();
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        filtro.doFilter(solicitud, respuesta, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cadena).doFilter(solicitud, respuesta);
        verify(jwtService, never()).esTokenValido(anyString());
    }

    @Test
    void debeIgnorarLaCabeceraCuandoNoEmpiezaConBearer() throws Exception {
        MockHttpServletRequest solicitud = solicitudConCabecera("Basic dXN1YXJpbzpjbGF2ZQ==");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        filtro.doFilter(solicitud, respuesta, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cadena).doFilter(solicitud, respuesta);
        verify(jwtService, never()).esTokenValido(anyString());
    }

    @Test
    void debeAutenticarAlUsuarioCuandoElTokenEsValidoYElUsuarioEstaActivo() throws Exception {
        MockHttpServletRequest solicitud = solicitudConCabecera("Bearer token-valido");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        when(jwtService.esTokenValido("token-valido")).thenReturn(true);
        when(jwtService.extraerEmail("token-valido")).thenReturn("caja@mermacero.pe");
        when(usuarioDetailsService.loadUserByUsername("caja@mermacero.pe")).thenReturn(usuario(false));

        filtro.doFilter(solicitud, respuesta, cadena);

        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertThat(autenticacion).isNotNull();
        assertThat(autenticacion.getName()).isEqualTo("caja@mermacero.pe");
        assertThat(autenticacion.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_CAJERO");
        assertThat(autenticacion.getDetails()).isNotNull();
        verify(cadena).doFilter(solicitud, respuesta);
    }

    @Test
    void debeNoAutenticarCuandoElTokenNoEsValido() throws Exception {
        MockHttpServletRequest solicitud = solicitudConCabecera("Bearer token-invalido");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        when(jwtService.esTokenValido("token-invalido")).thenReturn(false);

        filtro.doFilter(solicitud, respuesta, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(usuarioDetailsService, never()).loadUserByUsername(anyString());
        verify(cadena).doFilter(solicitud, respuesta);
    }

    @Test
    void debeNoAutenticarCuandoElUsuarioDelTokenEstaDesactivado() throws Exception {
        MockHttpServletRequest solicitud = solicitudConCabecera("Bearer token-valido");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        when(jwtService.esTokenValido("token-valido")).thenReturn(true);
        when(jwtService.extraerEmail("token-valido")).thenReturn("caja@mermacero.pe");
        when(usuarioDetailsService.loadUserByUsername("caja@mermacero.pe")).thenReturn(usuario(true));

        filtro.doFilter(solicitud, respuesta, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cadena).doFilter(solicitud, respuesta);
    }

    @Test
    void debeNoAutenticarCuandoElUsuarioDelTokenYaNoExiste() throws Exception {
        MockHttpServletRequest solicitud = solicitudConCabecera("Bearer token-valido");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        when(jwtService.esTokenValido("token-valido")).thenReturn(true);
        when(jwtService.extraerEmail("token-valido")).thenReturn("eliminado@mermacero.pe");
        when(usuarioDetailsService.loadUserByUsername("eliminado@mermacero.pe"))
                .thenThrow(new UsernameNotFoundException("No existe un usuario con el email eliminado@mermacero.pe."));

        filtro.doFilter(solicitud, respuesta, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cadena).doFilter(solicitud, respuesta);
    }

    @Test
    void debeConservarLaAutenticacionExistenteCuandoYaHayUnUsuarioEnElContexto() throws Exception {
        UsernamePasswordAuthenticationToken existente = new UsernamePasswordAuthenticationToken(
                "otro@mermacero.pe", null, usuario(false).getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(existente);
        MockHttpServletRequest solicitud = solicitudConCabecera("Bearer token-valido");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        when(jwtService.esTokenValido("token-valido")).thenReturn(true);

        filtro.doFilter(solicitud, respuesta, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(existente);
        verify(usuarioDetailsService, never()).loadUserByUsername(anyString());
        verify(cadena).doFilter(solicitud, respuesta);
    }

    private MockHttpServletRequest solicitudConCabecera(String valor) {
        MockHttpServletRequest solicitud = new MockHttpServletRequest();
        solicitud.addHeader("Authorization", valor);
        return solicitud;
    }

    private UserDetails usuario(boolean desactivado) {
        return User.withUsername("caja@mermacero.pe")
                .password("hash")
                .roles("CAJERO")
                .disabled(desactivado)
                .build();
    }
}
