package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.LoteServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LoteController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class LoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoteServicio loteServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeListarLosLotesConStockDeUnInsumo() throws Exception {
        when(loteServicio.listarConStockPorInsumo(2L)).thenReturn(List.of(loteDePrueba(5L, 10)));

        mockMvc.perform(get("/api/lotes").param("insumoId", "2").with(cocinero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].insumoId").value(2))
                .andExpect(jsonPath("$[0].insumoNombre").value("Papa amarilla"))
                .andExpect(jsonPath("$[0].unidadMedida").value("KG"))
                .andExpect(jsonPath("$[0].cantidadDisponible").value(12.5))
                .andExpect(jsonPath("$[0].fechaVencimiento").value(LocalDate.now().plusDays(10).toString()))
                .andExpect(jsonPath("$[0].diasRestantes").value(10));
    }

    @Test
    void debeResponder400CuandoFaltaElParametroInsumoId() throws Exception {
        mockMvc.perform(get("/api/lotes").with(cocinero()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el parámetro insumoId."));
    }

    @Test
    void debeListarLosLotesPorVencerConSieteDiasPorDefecto() throws Exception {
        when(loteServicio.listarPorVencer(7)).thenReturn(List.of(loteDePrueba(5L, -2)));

        mockMvc.perform(get("/api/lotes/por-vencer").with(cocinero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].diasRestantes").value(-2));

        verify(loteServicio).listarPorVencer(7);
    }

    @Test
    void debeListarLosLotesPorVencerConLosDiasIndicados() throws Exception {
        when(loteServicio.listarPorVencer(30)).thenReturn(List.of());

        mockMvc.perform(get("/api/lotes/por-vencer").param("dias", "30").with(cocinero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(loteServicio).listarPorVencer(30);
    }

    @Test
    void debeResponder400CuandoLosDiasSonNegativos() throws Exception {
        when(loteServicio.listarPorVencer(-1))
                .thenThrow(new SolicitudInvalidaException("El número de días no puede ser negativo."));

        mockMvc.perform(get("/api/lotes/por-vencer").param("dias", "-1").with(cocinero()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El número de días no puede ser negativo."));
    }

    @Test
    void debeResponder400CuandoLosDiasNoSonNumericos() throws Exception {
        mockMvc.perform(get("/api/lotes/por-vencer").param("dias", "abc").with(cocinero()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'dias' tiene un valor no válido."));
    }

    private RequestPostProcessor cocinero() {
        return user("cocina@mermacero.pe").roles("COCINERO");
    }

    private Lote loteDePrueba(Long id, int diasParaVencer) {
        Insumo papa = new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", BigDecimal.ONE);
        ReflectionTestUtils.setField(papa, "id", 2L);
        Lote lote = new Lote(papa, new BigDecimal("12.500"), new BigDecimal("3.5000"), LocalDate.now().plusDays(diasParaVencer));
        ReflectionTestUtils.setField(lote, "id", id);
        return lote;
    }
}
