package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.RolRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioServicio {

    private final UsuarioRepositorio usuarioRepositorio;
    private final RolRepositorio rolRepositorio;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServicio(UsuarioRepositorio usuarioRepositorio, RolRepositorio rolRepositorio,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.rolRepositorio = rolRepositorio;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario registrar(String nombre, String email, String password, String nombreRol, boolean activo) {
        if (password == null || password.isBlank()) {
            throw new SolicitudInvalidaException("La contraseña es obligatoria al crear un usuario.");
        }
        Rol rol = buscarRol(nombreRol);
        validarEmailLibre(usuarioRepositorio.existsByEmailIgnoreCase(email), email);
        Usuario usuario = new Usuario(nombre, email, passwordEncoder.encode(password), rol);
        usuario.setActivo(activo);
        return usuarioRepositorio.save(usuario);
    }

    @Transactional
    public Usuario actualizar(Long id, String nombre, String email, String password, String nombreRol,
                              boolean activo, String emailAutenticado) {
        Usuario usuario = buscarUsuario(id);
        validarAutoedicion(usuario, nombreRol, activo, emailAutenticado);
        Rol rol = buscarRol(nombreRol);
        validarEmailLibre(usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot(email, id), email);
        usuario.setNombre(nombre);
        usuario.setEmail(email);
        usuario.setRol(rol);
        usuario.setActivo(activo);
        if (password != null && !password.isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(password));
        }
        return usuario;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepositorio.findAll(Sort.by("nombre"));
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el ID " + id + "."));
    }

    private Rol buscarRol(String nombre) {
        return rolRepositorio.findByNombre(nombre)
                .orElseThrow(() -> new SolicitudInvalidaException("No existe el rol " + nombre + "."));
    }

    private void validarEmailLibre(boolean existe, String email) {
        if (existe) {
            throw new RecursoDuplicadoException("Ya existe un usuario con el email " + email + ".");
        }
    }

    private void validarAutoedicion(Usuario usuario, String nombreRol, boolean activo, String emailAutenticado) {
        if (!usuario.getEmail().equalsIgnoreCase(emailAutenticado)) {
            return;
        }
        if (!activo) {
            throw new ReglaNegocioException("No puedes desactivar tu propio usuario.");
        }
        if (!usuario.getRol().getNombre().equals(nombreRol)) {
            throw new ReglaNegocioException("No puedes cambiar tu propio rol.");
        }
    }
}
