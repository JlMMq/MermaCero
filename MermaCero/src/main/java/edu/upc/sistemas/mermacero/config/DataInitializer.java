package edu.upc.sistemas.mermacero.config;

import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.RolRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String EMAIL_ADMINISTRADOR = "admin@mermacero.pe";
    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";

    private final UsuarioRepositorio usuarioRepositorio;
    private final RolRepositorio rolRepositorio;
    private final PasswordEncoder passwordEncoder;
    private final String passwordAdministrador;

    public DataInitializer(UsuarioRepositorio usuarioRepositorio, RolRepositorio rolRepositorio,
                           PasswordEncoder passwordEncoder, @Value("${admin.password}") String passwordAdministrador) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.rolRepositorio = rolRepositorio;
        this.passwordEncoder = passwordEncoder;
        this.passwordAdministrador = passwordAdministrador;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        if (usuarioRepositorio.count() > 0) {
            return;
        }
        Rol rol = rolRepositorio.findByNombre(ROL_ADMINISTRADOR)
                .orElseGet(() -> rolRepositorio.save(new Rol(ROL_ADMINISTRADOR)));
        Usuario administrador = new Usuario(
                "Administrador",
                EMAIL_ADMINISTRADOR,
                passwordEncoder.encode(passwordAdministrador),
                rol);
        usuarioRepositorio.save(administrador);
        log.info("Usuario administrador inicial creado: {}", EMAIL_ADMINISTRADOR);
    }
}
