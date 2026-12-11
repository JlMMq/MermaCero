package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.repositorio.MermaAgrupada;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.CostoMotivo;
import edu.upc.sistemas.mermacero.servicio.MermaServicio;
import edu.upc.sistemas.mermacero.servicio.ReporteMermas;
import edu.upc.sistemas.mermacero.servicio.ResumenMermasMes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReporteController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class ReporteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MermaServicio mermaServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeDevolverElReporteAgrupadoPorInsumoYMotivo() throws Exception {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        MermaAgrupada fila = new MermaAgrupada(2L, "Papa amarilla", UnidadMedida.KG, MotivoMerma.VENCIMIENTO,
                new BigDecimal("12.500"), new BigDecimal("43.75"));
        when(mermaServicio.reportar(desde, hasta)).thenReturn(new ReporteMermas(
                desde, hasta, new BigDecimal("43.75"), List.of(fila),
                List.of(new CostoMotivo(MotivoMerma.VENCIMIENTO, new BigDecimal("43.75")))));

        mockMvc.perform(get("/api/reportes/mermas")
                        .param("desde", "2026-12-01")
                        .param("hasta", "2026-12-31")
                        .with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desde").value("2026-12-01"))
                .andExpect(jsonPath("$.hasta").value("2026-12-31"))
                .andExpect(jsonPath("$.costoTotal").value(43.75))
                .andExpect(jsonPath("$.filas[0].insumoId").value(2))
                .andExpect(jsonPath("$.filas[0].insumoNombre").value("Papa amarilla"))
                .andExpect(jsonPath("$.filas[0].unidadMedida").value("KG"))
                .andExpect(jsonPath("$.filas[0].motivo").value("VENCIMIENTO"))
                .andExpect(jsonPath("$.filas[0].cantidad").value(12.5))
                .andExpect(jsonPath("$.filas[0].costo").value(43.75))
                .andExpect(jsonPath("$.porMotivo[0].motivo").value("VENCIMIENTO"))
                .andExpect(jsonPath("$.porMotivo[0].costo").value(43.75));
    }

    @Test
    void debeResponder400CuandoLaFechaInicialEsMayorQueLaFinal() throws Exception {
        LocalDate desde = LocalDate.of(2026, 12, 10);
        LocalDate hasta = LocalDate.of(2026, 12, 9);
        when(mermaServicio.reportar(desde, hasta))
                .thenThrow(new SolicitudInvalidaException("La fecha inicial no puede ser mayor que la final."));

        mockMvc.perform(get("/api/reportes/mermas")
                        .param("desde", "2026-12-10")
                        .param("hasta", "2026-12-09")
                        .with(administrador()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La fecha inicial no puede ser mayor que la final."));
    }

    @Test
    void debeResponder400CuandoFaltaUnaDeLasFechas() throws Exception {
        mockMvc.perform(get("/api/reportes/mermas").param("desde", "2026-12-01").with(administrador()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el parámetro hasta."));
    }

    @Test
    void debeResponder400CuandoUnaFechaTieneFormatoInvalido() throws Exception {
        mockMvc.perform(get("/api/reportes/mermas")
                        .param("desde", "01/12/2026")
                        .param("hasta", "2026-12-31")
                        .with(administrador()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'desde' tiene un valor no válido."));
    }

    @Test
    void debeDevolverElResumenDeMermasDelMesEnCurso() throws Exception {
        when(mermaServicio.resumirMesActual())
                .thenReturn(new ResumenMermasMes(2026, 12, new BigDecimal("125.40"), 8L));

        mockMvc.perform(get("/api/reportes/mermas/mes-actual").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.anio").value(2026))
                .andExpect(jsonPath("$.mes").value(12))
                .andExpect(jsonPath("$.costoTotal").value(125.4))
                .andExpect(jsonPath("$.cantidadMermas").value(8));
    }

    private RequestPostProcessor administrador() {
        return user("admin@mermacero.pe").roles("ADMINISTRADOR");
    }
}
