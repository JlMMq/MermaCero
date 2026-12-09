package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.api.dto.AuthResponse;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServicio {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepositorio usuarioRepositorio;
    private final JwtService jwtService;

    public AuthServicio(AuthenticationManager authenticationManager, UsuarioRepositorio usuarioRepositorio,
                        JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepositorio = usuarioRepositorio;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public AuthResponse iniciarSesion(String email, String password) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        Usuario usuario = usuarioRepositorio.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el email " + email + "."));
        String token = jwtService.generarToken(usuario.getEmail(), usuario.getRol().getNombre());
        return AuthResponse.desdeEntidad(usuario, token);
    }
}
