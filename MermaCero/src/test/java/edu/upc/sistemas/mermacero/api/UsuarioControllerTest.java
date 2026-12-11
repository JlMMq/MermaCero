package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.UsuarioRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.UsuarioServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UsuarioServicio usuarioServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeListarLosUsuariosSinExponerLaContrasena() throws Exception {
        when(usuarioServicio.listar()).thenReturn(List.of(usuarioDePrueba(2L)));

        mockMvc.perform(get("/api/usuarios").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].nombre").value("María Quispe"))
                .andExpect(jsonPath("$[0].email").value("maria@mermacero.pe"))
                .andExpect(jsonPath("$[0].rol").value("CAJERO"))
                .andExpect(jsonPath("$[0].activo").value(true))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void debeRegistrarUnUsuarioYResponder201ConLaUbicacion() throws Exception {
        when(usuarioServicio.registrar("María Quispe", "maria@mermacero.pe", "clave1234", "CAJERO", true))
                .thenReturn(usuarioDePrueba(2L));

        mockMvc.perform(post("/api/usuarios")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("clave1234", "CAJERO", true)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/usuarios/2"))
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.rol").value("CAJERO"));
    }

    @Test
    void debeResponder400CuandoLaContrasenaTieneMenosDeOchoCaracteres() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("corta", "CAJERO", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("password")));
    }

    @Test
    void debeResponder400CuandoElRolNoExiste() throws Exception {
        when(usuarioServicio.registrar(any(), any(), any(), any(), any(Boolean.class)))
                .thenThrow(new SolicitudInvalidaException("No existe el rol GERENTE."));

        mockMvc.perform(post("/api/usuarios")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("clave1234", "GERENTE", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No existe el rol GERENTE."));
    }

    @Test
    void debeResponder409CuandoElEmailYaExiste() throws Exception {
        when(usuarioServicio.registrar(any(), any(), any(), any(), any(Boolean.class)))
                .thenThrow(new RecursoDuplicadoException("Ya existe un usuario con el email maria@mermacero.pe."));

        mockMvc.perform(post("/api/usuarios")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("clave1234", "CAJERO", true)))
                .andExpect(status().isConflict());
    }

    @Test
    void debeActualizarUnUsuarioConElEmailDelAdministradorAutenticado() throws Exception {
        when(usuarioServicio.actualizar(2L, "María Quispe", "maria@mermacero.pe", null, "CAJERO", true,
                "admin@mermacero.pe")).thenReturn(usuarioDePrueba(2L));

        mockMvc.perform(put("/api/usuarios/2")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(null, "CAJERO", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));

        verify(usuarioServicio).actualizar(2L, "María Quispe", "maria@mermacero.pe", null, "CAJERO", true,
                "admin@mermacero.pe");
    }

    @Test
    void debeResponder404AlActualizarUnUsuarioInexistente() throws Exception {
        when(usuarioServicio.actualizar(any(), any(), any(), any(), any(), any(Boolean.class), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un usuario con el ID 99."));

        mockMvc.perform(put("/api/usuarios/99")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(null, "CAJERO", true)))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeResponder422CuandoElAdministradorIntentaDesactivarseASiMismo() throws Exception {
        when(usuarioServicio.actualizar(any(), any(), any(), any(), any(), any(Boolean.class), any()))
                .thenThrow(new ReglaNegocioException("No puedes desactivar tu propio usuario."));

        mockMvc.perform(put("/api/usuarios/1")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(null, "ADMINISTRADOR", false)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value("No puedes desactivar tu propio usuario."));
    }

    private RequestPostProcessor administrador() {
        return user("admin@mermacero.pe").roles("ADMINISTRADOR");
    }

    private String cuerpo(String password, String rol, boolean activo) {
        return objectMapper.writeValueAsString(
                new UsuarioRequest("María Quispe", "maria@mermacero.pe", password, rol, activo));
    }

    private Usuario usuarioDePrueba(Long id) {
        Usuario usuario = new Usuario("María Quispe", "maria@mermacero.pe", "hash", new Rol("CAJERO"));
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }
}
