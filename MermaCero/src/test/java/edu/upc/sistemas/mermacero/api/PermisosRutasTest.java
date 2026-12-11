package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.AuthServicio;
import edu.upc.sistemas.mermacero.servicio.CompraServicio;
import edu.upc.sistemas.mermacero.servicio.InsumoServicio;
import edu.upc.sistemas.mermacero.servicio.LoteServicio;
import edu.upc.sistemas.mermacero.servicio.MermaServicio;
import edu.upc.sistemas.mermacero.servicio.PlatoServicio;
import edu.upc.sistemas.mermacero.servicio.ProveedorServicio;
import edu.upc.sistemas.mermacero.servicio.UsuarioServicio;
import edu.upc.sistemas.mermacero.servicio.VentaServicio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class PermisosRutasTest {

    private static final String ADMINISTRADOR = "ADMINISTRADOR";
    private static final String COCINERO = "COCINERO";
    private static final String CAJERO = "CAJERO";
    private static final List<String> ROLES = List.of(ADMINISTRADOR, COCINERO, CAJERO);

    private record Ruta(HttpMethod metodo, String ruta, Set<String> rolesPermitidos) {

        @Override
        public String toString() {
            return metodo + " " + ruta;
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthServicio authServicio;

    @MockitoBean
    private InsumoServicio insumoServicio;

    @MockitoBean
    private PlatoServicio platoServicio;

    @MockitoBean
    private ProveedorServicio proveedorServicio;

    @MockitoBean
    private CompraServicio compraServicio;

    @MockitoBean
    private VentaServicio ventaServicio;

    @MockitoBean
    private LoteServicio loteServicio;

    @MockitoBean
    private MermaServicio mermaServicio;

    @MockitoBean
    private UsuarioServicio usuarioServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    static Stream<Ruta> rutas() {
        Set<String> soloAdministrador = Set.of(ADMINISTRADOR);
        Set<String> administradorYCocinero = Set.of(ADMINISTRADOR, COCINERO);
        Set<String> administradorYCajero = Set.of(ADMINISTRADOR, CAJERO);
        Set<String> todos = Set.of(ADMINISTRADOR, COCINERO, CAJERO);
        return Stream.of(
                new Ruta(HttpMethod.GET, "/api/usuarios", soloAdministrador),
                new Ruta(HttpMethod.POST, "/api/usuarios", soloAdministrador),
                new Ruta(HttpMethod.PUT, "/api/usuarios/abc", soloAdministrador),
                new Ruta(HttpMethod.GET, "/api/platos", todos),
                new Ruta(HttpMethod.GET, "/api/platos/abc", todos),
                new Ruta(HttpMethod.POST, "/api/platos", soloAdministrador),
                new Ruta(HttpMethod.PUT, "/api/platos/abc", soloAdministrador),
                new Ruta(HttpMethod.PUT, "/api/platos/abc/receta", soloAdministrador),
                new Ruta(HttpMethod.GET, "/api/insumos", administradorYCocinero),
                new Ruta(HttpMethod.GET, "/api/insumos/alertas-stock", administradorYCocinero),
                new Ruta(HttpMethod.GET, "/api/insumos/abc", administradorYCocinero),
                new Ruta(HttpMethod.POST, "/api/insumos", soloAdministrador),
                new Ruta(HttpMethod.PUT, "/api/insumos/abc", soloAdministrador),
                new Ruta(HttpMethod.DELETE, "/api/insumos/abc", soloAdministrador),
                new Ruta(HttpMethod.GET, "/api/lotes", administradorYCocinero),
                new Ruta(HttpMethod.GET, "/api/lotes/por-vencer", administradorYCocinero),
                new Ruta(HttpMethod.GET, "/api/proveedores", soloAdministrador),
                new Ruta(HttpMethod.POST, "/api/proveedores", soloAdministrador),
                new Ruta(HttpMethod.POST, "/api/compras", soloAdministrador),
                new Ruta(HttpMethod.GET, "/api/ventas", administradorYCajero),
                new Ruta(HttpMethod.POST, "/api/ventas", administradorYCajero),
                new Ruta(HttpMethod.PATCH, "/api/ventas/abc/anular", administradorYCajero),
                new Ruta(HttpMethod.GET, "/api/mermas", administradorYCocinero),
                new Ruta(HttpMethod.POST, "/api/mermas", administradorYCocinero),
                new Ruta(HttpMethod.GET, "/api/reportes/mermas", soloAdministrador));
    }

    static Stream<Arguments> rutasConRolPermitido() {
        return rutas().flatMap(ruta -> ROLES.stream()
                .filter(rol -> ruta.rolesPermitidos().contains(rol))
                .map(rol -> Arguments.of(ruta, rol)));
    }

    static Stream<Arguments> rutasConRolNoPermitido() {
        return rutas().flatMap(ruta -> ROLES.stream()
                .filter(rol -> !ruta.rolesPermitidos().contains(rol))
                .map(rol -> Arguments.of(ruta, rol)));
    }

    @ParameterizedTest(name = "{1} accede a {0}")
    @MethodSource("rutasConRolPermitido")
    void debePermitirElAccesoCuandoElRolTienePermiso(Ruta ruta, String rol) throws Exception {
        int estado = mockMvc.perform(request(ruta.metodo(), ruta.ruta())
                        .with(user("usuario@mermacero.pe").roles(rol))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn().getResponse().getStatus();

        assertThat(estado).isNotIn(401, 403);
    }

    @ParameterizedTest(name = "{1} no accede a {0}")
    @MethodSource("rutasConRolNoPermitido")
    void debeResponder403CuandoElRolNoTienePermiso(Ruta ruta, String rol) throws Exception {
        mockMvc.perform(request(ruta.metodo(), ruta.ruta())
                        .with(user("usuario@mermacero.pe").roles(rol))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.mensaje").value("No tiene permisos para acceder a este recurso."));
    }

    @ParameterizedTest(name = "sin token no accede a {0}")
    @MethodSource("rutas")
    void debeResponder401CuandoNoHayToken(Ruta ruta) throws Exception {
        mockMvc.perform(request(ruta.metodo(), ruta.ruta())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").value("Debe iniciar sesión para acceder a este recurso."));
    }

    @Test
    void debePermitirElInicioDeSesionSinToken() throws Exception {
        int estado = mockMvc.perform(request(HttpMethod.POST, "/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn().getResponse().getStatus();

        assertThat(estado).isNotIn(401, 403);
    }
}
