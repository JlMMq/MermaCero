package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.PlatoRequest;
import edu.upc.sistemas.mermacero.api.dto.RecetaDetalleRequest;
import edu.upc.sistemas.mermacero.api.dto.RecetaRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.CostoPlato;
import edu.upc.sistemas.mermacero.servicio.ItemReceta;
import edu.upc.sistemas.mermacero.servicio.PlatoServicio;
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

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlatoController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class PlatoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PlatoServicio platoServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeRegistrarUnPlatoYResponder201ConLaUbicacion() throws Exception {
        Plato plato = platoDePrueba(4L);
        when(platoServicio.registrar(eq("Lomo saltado"), eq("Platos de fondo"), any(BigDecimal.class))).thenReturn(plato);
        when(platoServicio.calcularCosto(any(Plato.class))).thenReturn(costoDePrueba(plato));

        mockMvc.perform(post("/api/platos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/platos/4"))
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.nombre").value("Lomo saltado"))
                .andExpect(jsonPath("$.precioVenta").value(28.5))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.costoEstimado").value(0.9))
                .andExpect(jsonPath("$.margen").value(96.84));
    }

    @Test
    void debeResponder400CuandoElPrecioDelPlatoEsCero() throws Exception {
        String cuerpo = objectMapper.writeValueAsString(new PlatoRequest("Lomo saltado", "Platos de fondo", BigDecimal.ZERO));

        mockMvc.perform(post("/api/platos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("precioVenta")));
    }

    @Test
    void debeResponder409CuandoYaExisteUnPlatoConElMismoNombre() throws Exception {
        when(platoServicio.registrar(any(), any(), any()))
                .thenThrow(new RecursoDuplicadoException("Ya existe un plato con el nombre Lomo saltado."));

        mockMvc.perform(post("/api/platos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un plato con el nombre Lomo saltado."));
    }

    @Test
    void debeListarLosPlatosParaCualquierUsuarioAutenticado() throws Exception {
        Plato plato = platoDePrueba(4L);
        when(platoServicio.listar()).thenReturn(List.of(plato));
        when(platoServicio.calcularCosto(any(Plato.class))).thenReturn(costoDePrueba(plato));

        mockMvc.perform(get("/api/platos").with(user("caja@mermacero.pe").roles("CAJERO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Lomo saltado"));
    }

    @Test
    void debeObtenerUnPlatoConSusEnlaces() throws Exception {
        Plato plato = platoDePrueba(4L);
        when(platoServicio.buscarPorId(4L)).thenReturn(plato);
        when(platoServicio.calcularCosto(any(Plato.class))).thenReturn(costoDePrueba(plato));

        mockMvc.perform(get("/api/platos/4").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$._links.self.href").value(endsWith("/api/platos/4")))
                .andExpect(jsonPath("$._links.platos.href").value(endsWith("/api/platos")))
                .andExpect(jsonPath("$._links.receta.href").value(endsWith("/api/platos/4/receta")))
                .andExpect(jsonPath("$._links.costo.href").value(endsWith("/api/platos/4/costo")));
    }

    @Test
    void debeResponder404CuandoNoExisteElPlato() throws Exception {
        when(platoServicio.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un plato con el ID 99."));

        mockMvc.perform(get("/api/platos/99").with(administrador()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un plato con el ID 99."));
    }

    @Test
    void debeActualizarUnPlato() throws Exception {
        Plato plato = platoDePrueba(4L);
        when(platoServicio.actualizar(eq(4L), eq("Lomo saltado"), eq("Platos de fondo"), any(BigDecimal.class)))
                .thenReturn(plato);
        when(platoServicio.calcularCosto(any(Plato.class))).thenReturn(costoDePrueba(plato));

        mockMvc.perform(put("/api/platos/4")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void debeResponder404AlActualizarUnPlatoInexistente() throws Exception {
        when(platoServicio.actualizar(eq(99L), any(), any(), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un plato con el ID 99."));

        mockMvc.perform(put("/api/platos/99")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeResponder409AlActualizarConUnNombreRepetido() throws Exception {
        when(platoServicio.actualizar(eq(4L), any(), any(), any()))
                .thenThrow(new RecursoDuplicadoException("Ya existe un plato con el nombre Lomo saltado."));

        mockMvc.perform(put("/api/platos/4")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isConflict());
    }

    @Test
    void debeDefinirLaRecetaYDevolverElDesgloseDeCosto() throws Exception {
        Plato plato = platoDePrueba(4L);
        when(platoServicio.definirReceta(eq(4L), any())).thenReturn(costoDePrueba(plato));

        mockMvc.perform(put("/api/platos/4/receta")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recetaValida()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platoId").value(4))
                .andExpect(jsonPath("$.platoNombre").value("Lomo saltado"))
                .andExpect(jsonPath("$.precioVenta").value(28.5))
                .andExpect(jsonPath("$.costoEstimado").value(0.9))
                .andExpect(jsonPath("$.margen").value(96.84))
                .andExpect(jsonPath("$.detalles[0].insumoId").value(2))
                .andExpect(jsonPath("$.detalles[0].insumoNombre").value("Papa amarilla"))
                .andExpect(jsonPath("$.detalles[0].unidadMedida").value("KG"))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(0.3))
                .andExpect(jsonPath("$.detalles[0].costoUnitario").value(3.0))
                .andExpect(jsonPath("$.detalles[0].subtotal").value(0.9));

        verify(platoServicio).definirReceta(4L,
                List.of(new ItemReceta(2L, new BigDecimal("0.300"))));
    }

    @Test
    void debeResponder400CuandoLaRecetaNoTieneDetalles() throws Exception {
        mockMvc.perform(put("/api/platos/4/receta")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecetaRequest(List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("detalles")));
    }

    @Test
    void debeResponder400CuandoLaRecetaRepiteUnInsumo() throws Exception {
        when(platoServicio.definirReceta(eq(4L), any()))
                .thenThrow(new SolicitudInvalidaException("El insumo con el ID 2 está repetido en la receta."));

        mockMvc.perform(put("/api/platos/4/receta")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recetaValida()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El insumo con el ID 2 está repetido en la receta."));
    }

    @Test
    void debeResponder404AlDefinirLaRecetaDeUnPlatoInexistente() throws Exception {
        when(platoServicio.definirReceta(eq(99L), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un plato con el ID 99."));

        mockMvc.perform(put("/api/platos/99/receta")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recetaValida()))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeCalcularElCostoDeUnPlato() throws Exception {
        when(platoServicio.calcularCosto(4L)).thenReturn(costoDePrueba(platoDePrueba(4L)));

        mockMvc.perform(get("/api/platos/4/costo").with(user("cocina@mermacero.pe").roles("COCINERO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platoId").value(4))
                .andExpect(jsonPath("$.costoEstimado").value(0.9));
    }

    @Test
    void debeResponder404AlCalcularElCostoDeUnPlatoInexistente() throws Exception {
        when(platoServicio.calcularCosto(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un plato con el ID 99."));

        mockMvc.perform(get("/api/platos/99/costo").with(administrador()))
                .andExpect(status().isNotFound());
    }

    private RequestPostProcessor administrador() {
        return user("admin@mermacero.pe").roles("ADMINISTRADOR");
    }

    private String cuerpoValido() {
        return objectMapper.writeValueAsString(
                new PlatoRequest("Lomo saltado", "Platos de fondo", new BigDecimal("28.50")));
    }

    private String recetaValida() {
        return objectMapper.writeValueAsString(
                new RecetaRequest(List.of(new RecetaDetalleRequest(2L, new BigDecimal("0.300")))));
    }

    private Plato platoDePrueba(Long id) {
        Plato plato = new Plato("Lomo saltado", "Platos de fondo", new BigDecimal("28.50"));
        ReflectionTestUtils.setField(plato, "id", id);
        return plato;
    }

    private CostoPlato costoDePrueba(Plato plato) {
        Insumo papa = new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", BigDecimal.ONE);
        ReflectionTestUtils.setField(papa, "id", 2L);
        papa.setCostoUnitario(new BigDecimal("3.0000"));
        return new CostoPlato(
                plato,
                List.of(new CostoPlato.LineaCosto(papa, new BigDecimal("0.300"), new BigDecimal("0.90"))),
                new BigDecimal("0.90"),
                new BigDecimal("96.84"));
    }
}
