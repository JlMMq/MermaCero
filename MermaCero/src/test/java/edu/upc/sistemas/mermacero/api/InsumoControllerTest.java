package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.InsumoRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.InsumoServicio;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InsumoController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class InsumoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InsumoServicio insumoServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeRegistrarUnInsumoYResponder201ConLaUbicacion() throws Exception {
        when(insumoServicio.registrar(eq("Papa amarilla"), eq(UnidadMedida.KG), eq("Tubérculos"), any(BigDecimal.class)))
                .thenReturn(insumoDePrueba(7L));

        mockMvc.perform(post("/api/insumos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/insumos/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nombre").value("Papa amarilla"))
                .andExpect(jsonPath("$.unidadMedida").value("KG"))
                .andExpect(jsonPath("$.categoria").value("Tubérculos"))
                .andExpect(jsonPath("$.stockMinimo").value(15))
                .andExpect(jsonPath("$.stockActual").value(0))
                .andExpect(jsonPath("$.costoUnitario").value(0));
    }

    @Test
    void debeResponder400CuandoElNombreDelInsumoEstaEnBlanco() throws Exception {
        String cuerpo = objectMapper.writeValueAsString(
                new InsumoRequest(" ", UnidadMedida.KG, "Tubérculos", new BigDecimal("15")));

        mockMvc.perform(post("/api/insumos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("nombre")));
    }

    @Test
    void debeResponder400CuandoElCuerpoNoEsJsonValido() throws Exception {
        mockMvc.perform(post("/api/insumos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{nombre:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es válido."));
    }

    @Test
    void debeResponder409CuandoYaExisteUnInsumoConElMismoNombre() throws Exception {
        when(insumoServicio.registrar(any(), any(), any(), any()))
                .thenThrow(new RecursoDuplicadoException("Ya existe un insumo con el nombre Papa amarilla."));

        mockMvc.perform(post("/api/insumos")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409))
                .andExpect(jsonPath("$.mensaje").value("Ya existe un insumo con el nombre Papa amarilla."));
    }

    @Test
    void debeListarLosInsumos() throws Exception {
        when(insumoServicio.listar()).thenReturn(List.of(insumoDePrueba(1L), insumoDePrueba(2L)));

        mockMvc.perform(get("/api/insumos").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].id").value(2));
    }

    @Test
    void debeListarLasAlertasDeStock() throws Exception {
        when(insumoServicio.listarAlertasStock()).thenReturn(List.of(insumoDePrueba(3L)));

        mockMvc.perform(get("/api/insumos/alertas-stock").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3));
    }

    @Test
    void debeObtenerUnInsumoConSusEnlaces() throws Exception {
        when(insumoServicio.buscarPorId(7L)).thenReturn(insumoDePrueba(7L));

        mockMvc.perform(get("/api/insumos/7").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$._links.self.href").value(org.hamcrest.Matchers.endsWith("/api/insumos/7")))
                .andExpect(jsonPath("$._links.insumos.href").value(org.hamcrest.Matchers.endsWith("/api/insumos")))
                .andExpect(jsonPath("$._links.alertas.href").value(org.hamcrest.Matchers.endsWith("/api/insumos/alertas-stock")));
    }

    @Test
    void debeResponder404CuandoNoExisteElInsumo() throws Exception {
        when(insumoServicio.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un insumo con el ID 99."));

        mockMvc.perform(get("/api/insumos/99").with(administrador()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404))
                .andExpect(jsonPath("$.mensaje").value("No existe un insumo con el ID 99."));
    }

    @Test
    void debeResponder400CuandoElIdDelInsumoNoEsNumerico() throws Exception {
        mockMvc.perform(get("/api/insumos/abc").with(administrador()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'id' tiene un valor no válido."));
    }

    @Test
    void debeActualizarUnInsumo() throws Exception {
        when(insumoServicio.actualizar(eq(7L), eq("Papa amarilla"), eq(UnidadMedida.KG), eq("Tubérculos"), any(BigDecimal.class)))
                .thenReturn(insumoDePrueba(7L));

        mockMvc.perform(put("/api/insumos/7")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nombre").value("Papa amarilla"));
    }

    @Test
    void debeResponder404AlActualizarUnInsumoInexistente() throws Exception {
        when(insumoServicio.actualizar(eq(99L), any(), any(), any(), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un insumo con el ID 99."));

        mockMvc.perform(put("/api/insumos/99")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeResponder409AlActualizarConUnNombreRepetido() throws Exception {
        when(insumoServicio.actualizar(eq(7L), any(), any(), any(), any()))
                .thenThrow(new RecursoDuplicadoException("Ya existe un insumo con el nombre Papa amarilla."));

        mockMvc.perform(put("/api/insumos/7")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isConflict());
    }

    @Test
    void debeEliminarUnInsumoYResponder204() throws Exception {
        mockMvc.perform(delete("/api/insumos/7").with(administrador()))
                .andExpect(status().isNoContent());

        verify(insumoServicio).eliminar(7L);
    }

    @Test
    void debeResponder404AlEliminarUnInsumoInexistente() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe un insumo con el ID 99."))
                .when(insumoServicio).eliminar(99L);

        mockMvc.perform(delete("/api/insumos/99").with(administrador()))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeResponder422AlEliminarUnInsumoConLotesORecetas() throws Exception {
        doThrow(new ReglaNegocioException("No se puede eliminar el insumo porque tiene lotes registrados."))
                .when(insumoServicio).eliminar(7L);

        mockMvc.perform(delete("/api/insumos/7").with(administrador()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.estado").value(422));
    }

    private RequestPostProcessor administrador() {
        return user("admin@mermacero.pe").roles("ADMINISTRADOR");
    }

    private String cuerpoValido() {
        return objectMapper.writeValueAsString(
                new InsumoRequest("Papa amarilla", UnidadMedida.KG, "Tubérculos", new BigDecimal("15")));
    }

    private Insumo insumoDePrueba(Long id) {
        Insumo insumo = new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", new BigDecimal("15"));
        ReflectionTestUtils.setField(insumo, "id", id);
        return insumo;
    }
}
