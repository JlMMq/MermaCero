package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.CompraRequest;
import edu.upc.sistemas.mermacero.api.dto.LoteCompraRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.modelo.Compra;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.CompraServicio;
import edu.upc.sistemas.mermacero.servicio.ItemCompra;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CompraController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class CompraControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CompraServicio compraServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeRegistrarLaCompraYResponder201ConElUsuarioDelToken() throws Exception {
        LocalDate hoy = LocalDate.now();
        LocalDate vencimiento = hoy.plusDays(30);
        when(compraServicio.registrar(any(), any(), any(), any())).thenReturn(compraDePrueba(hoy, vencimiento));

        mockMvc.perform(post("/api/compras")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(hoy, vencimiento)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/compras/9"))
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.fecha").value(hoy.toString()))
                .andExpect(jsonPath("$.total").value(87.5))
                .andExpect(jsonPath("$.proveedorId").value(1))
                .andExpect(jsonPath("$.proveedorRazonSocial").value("Distribuidora Andina S.A.C."))
                .andExpect(jsonPath("$.usuarioNombre").value("Administrador"))
                .andExpect(jsonPath("$.lotes[0].id").value(5))
                .andExpect(jsonPath("$.lotes[0].insumoId").value(2))
                .andExpect(jsonPath("$.lotes[0].insumoNombre").value("Papa amarilla"))
                .andExpect(jsonPath("$.lotes[0].unidadMedida").value("KG"))
                .andExpect(jsonPath("$.lotes[0].cantidad").value(25.0))
                .andExpect(jsonPath("$.lotes[0].costoUnitario").value(3.5))
                .andExpect(jsonPath("$.lotes[0].fechaVencimiento").value(vencimiento.toString()));

        verify(compraServicio).registrar(1L, hoy,
                List.of(new ItemCompra(2L, new BigDecimal("25.000"), new BigDecimal("3.5000"), vencimiento)),
                "admin@mermacero.pe");
    }

    @Test
    void debeResponder400CuandoLaFechaDeVencimientoYaPaso() throws Exception {
        LocalDate hoy = LocalDate.now();

        mockMvc.perform(post("/api/compras")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(hoy, hoy.minusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("fechaVencimiento")));
    }

    @Test
    void debeResponder400CuandoLaFechaDeLaCompraEsFutura() throws Exception {
        LocalDate hoy = LocalDate.now();

        mockMvc.perform(post("/api/compras")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(hoy.plusDays(1), hoy.plusDays(30))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("fecha")));
    }

    @Test
    void debeResponder400CuandoLaCompraNoTieneLotes() throws Exception {
        String cuerpo = objectMapper.writeValueAsString(new CompraRequest(1L, LocalDate.now(), List.of()));

        mockMvc.perform(post("/api/compras")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("lotes")));
    }

    @Test
    void debeResponder404CuandoNoExisteElProveedor() throws Exception {
        LocalDate hoy = LocalDate.now();
        when(compraServicio.registrar(any(), any(), any(), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un proveedor con el ID 1."));

        mockMvc.perform(post("/api/compras")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(hoy, hoy.plusDays(30))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un proveedor con el ID 1."));
    }

    private RequestPostProcessor administrador() {
        return user("admin@mermacero.pe").roles("ADMINISTRADOR");
    }

    private String cuerpo(LocalDate fecha, LocalDate vencimiento) {
        return objectMapper.writeValueAsString(new CompraRequest(1L, fecha, List.of(
                new LoteCompraRequest(2L, new BigDecimal("25.000"), new BigDecimal("3.5000"), vencimiento))));
    }

    private Compra compraDePrueba(LocalDate fecha, LocalDate vencimiento) {
        Proveedor proveedor = new Proveedor("20512345678", "Distribuidora Andina S.A.C.");
        ReflectionTestUtils.setField(proveedor, "id", 1L);
        Usuario usuario = new Usuario("Administrador", "admin@mermacero.pe", "hash", new Rol("ADMINISTRADOR"));
        Insumo papa = new Insumo("Papa amarilla", UnidadMedida.KG, "Tubérculos", BigDecimal.ONE);
        ReflectionTestUtils.setField(papa, "id", 2L);
        Lote lote = new Lote(papa, new BigDecimal("25.000"), new BigDecimal("3.5000"), vencimiento);
        ReflectionTestUtils.setField(lote, "id", 5L);
        Compra compra = new Compra(fecha, proveedor, usuario);
        compra.agregarLote(lote);
        compra.setTotal(new BigDecimal("87.50"));
        ReflectionTestUtils.setField(compra, "id", 9L);
        return compra;
    }
}
