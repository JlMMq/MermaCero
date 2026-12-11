package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.MermaRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.StockInsuficienteException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Merma;
import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.MermaServicio;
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
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MermaController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class MermaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MermaServicio mermaServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeRegistrarLaMermaYResponder201ConElUsuarioDelToken() throws Exception {
        when(mermaServicio.registrar(any(), any(), any(), any())).thenReturn(mermaDePrueba());

        mockMvc.perform(post("/api/mermas")
                        .with(cocinero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/mermas/6"))
                .andExpect(jsonPath("$.id").value(6))
                .andExpect(jsonPath("$.insumoId").value(2))
                .andExpect(jsonPath("$.insumoNombre").value("Papa amarilla"))
                .andExpect(jsonPath("$.loteId").value(5))
                .andExpect(jsonPath("$.unidadMedida").value("KG"))
                .andExpect(jsonPath("$.cantidad").value(2.5))
                .andExpect(jsonPath("$.motivo").value("DETERIORO"))
                .andExpect(jsonPath("$.costo").value(8.75))
                .andExpect(jsonPath("$.fecha").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.usuarioNombre").value("Cocinero"));

        verify(mermaServicio).registrar(5L, new BigDecimal("2.500"), MotivoMerma.DETERIORO, "cocina@mermacero.pe");
    }

    @Test
    void debeResponder400CuandoLaCantidadEsCero() throws Exception {
        String cuerpo = objectMapper.writeValueAsString(new MermaRequest(5L, BigDecimal.ZERO, MotivoMerma.DETERIORO));

        mockMvc.perform(post("/api/mermas")
                        .with(cocinero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("cantidad")));
    }

    @Test
    void debeResponder400CuandoElMotivoNoExiste() throws Exception {
        mockMvc.perform(post("/api/mermas")
                        .with(cocinero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loteId\":5,\"cantidad\":2.5,\"motivo\":\"ROBO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es válido."));
    }

    @Test
    void debeResponder404CuandoNoExisteElLote() throws Exception {
        when(mermaServicio.registrar(any(), any(), any(), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un lote con el ID 5."));

        mockMvc.perform(post("/api/mermas")
                        .with(cocinero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un lote con el ID 5."));
    }

    @Test
    void debeResponder422CuandoLaMermaSuperaElStockDelLote() throws Exception {
        when(mermaServicio.registrar(any(), any(), any(), any()))
                .thenThrow(new StockInsuficienteException(
                        "Stock insuficiente en el lote 5 de Papa amarilla: se requieren 5.000 KG y solo hay 3.000 KG disponibles."));

        mockMvc.perform(post("/api/mermas")
                        .with(cocinero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.estado").value(422));
    }

    @Test
    void debeListarLasMermasDeHoyCuandoNoSeIndicaLaFecha() throws Exception {
        when(mermaServicio.listarPorFecha(null)).thenReturn(List.of(mermaDePrueba()));

        mockMvc.perform(get("/api/mermas").with(cocinero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(6));
    }

    @Test
    void debeListarLasMermasDeLaFechaIndicada() throws Exception {
        when(mermaServicio.listarPorFecha(LocalDate.of(2026, 12, 8))).thenReturn(List.of());

        mockMvc.perform(get("/api/mermas").param("fecha", "2026-12-08").with(cocinero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private RequestPostProcessor cocinero() {
        return user("cocina@mermacero.pe").roles("COCINERO");
    }

    private String cuerpoValido() {
        return objectMapper.writeValueAsString(new MermaRequest(5L, new BigDecimal("2.500"), MotivoMerma.DETERIORO));
    }

    private Merma mermaDePrueba() {
        Insumo papa = new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", BigDecimal.ONE);
        ReflectionTestUtils.setField(papa, "id", 2L);
        Lote lote = new Lote(papa, new BigDecimal("6.000"), new BigDecimal("3.5000"), LocalDate.now().plusDays(5));
        ReflectionTestUtils.setField(lote, "id", 5L);
        Usuario cocinero = new Usuario("Cocinero", "cocina@mermacero.pe", "hash", new Rol("COCINERO"));
        Merma merma = new Merma(papa, lote, new BigDecimal("2.500"), MotivoMerma.DETERIORO,
                new BigDecimal("8.75"), LocalDate.now(), cocinero);
        ReflectionTestUtils.setField(merma, "id", 6L);
        return merma;
    }
}
