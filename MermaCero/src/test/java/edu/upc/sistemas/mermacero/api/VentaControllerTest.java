package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.AnulacionRequest;
import edu.upc.sistemas.mermacero.api.dto.DetalleVentaRequest;
import edu.upc.sistemas.mermacero.api.dto.VentaRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.excepcion.StockInsuficienteException;
import edu.upc.sistemas.mermacero.modelo.EstadoVenta;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.modelo.Venta;
import edu.upc.sistemas.mermacero.modelo.VentaDetalle;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.ItemVenta;
import edu.upc.sistemas.mermacero.servicio.VentaServicio;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VentaController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class VentaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private VentaServicio ventaServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeRegistrarLaVentaYResponder201ConElCajeroDelToken() throws Exception {
        when(ventaServicio.registrar(any(), any())).thenReturn(ventaDePrueba());

        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/ventas/8"))
                .andExpect(jsonPath("$.id").value(8))
                .andExpect(jsonPath("$.total").value(57.0))
                .andExpect(jsonPath("$.estado").value("REGISTRADA"))
                .andExpect(jsonPath("$.motivoAnulacion").doesNotExist())
                .andExpect(jsonPath("$.fechaAnulacion").doesNotExist())
                .andExpect(jsonPath("$.usuarioNombre").value("Cajero"))
                .andExpect(jsonPath("$.detalles[0].id").value(3))
                .andExpect(jsonPath("$.detalles[0].platoId").value(1))
                .andExpect(jsonPath("$.detalles[0].platoNombre").value("Lomo saltado"))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(2))
                .andExpect(jsonPath("$.detalles[0].precioUnitario").value(28.5))
                .andExpect(jsonPath("$.detalles[0].subtotal").value(57.0));

        verify(ventaServicio).registrar(List.of(new ItemVenta(1L, 2)), "caja@mermacero.pe");
    }

    @Test
    void debeResponder400CuandoLaVentaNoTieneDetalles() throws Exception {
        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VentaRequest(List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("detalles")));
    }

    @Test
    void debeResponder400CuandoLaCantidadEsCero() throws Exception {
        String cuerpo = objectMapper.writeValueAsString(new VentaRequest(List.of(new DetalleVentaRequest(1L, 0))));

        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("cantidad")));
    }

    @Test
    void debeResponder400CuandoUnPlatoSeRepite() throws Exception {
        when(ventaServicio.registrar(any(), any()))
                .thenThrow(new SolicitudInvalidaException("El plato con el ID 1 está repetido en la venta."));

        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El plato con el ID 1 está repetido en la venta."));
    }

    @Test
    void debeResponder404CuandoNoExisteElPlato() throws Exception {
        when(ventaServicio.registrar(any(), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un plato con el ID 1."));

        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeResponder422CuandoElStockEsInsuficiente() throws Exception {
        when(ventaServicio.registrar(any(), any()))
                .thenThrow(new StockInsuficienteException(
                        "Stock insuficiente del insumo Papa amarilla: se requieren 5.000 KG y solo hay 3.000 KG disponibles."));

        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.estado").value(422))
                .andExpect(jsonPath("$.mensaje").value(containsString("Stock insuficiente")));
    }

    @Test
    void debeResponder422CuandoElPlatoNoTieneReceta() throws Exception {
        when(ventaServicio.registrar(any(), any()))
                .thenThrow(new ReglaNegocioException("El plato Lomo saltado no tiene receta definida."));

        mockMvc.perform(post("/api/ventas")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoValido()))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void debeListarLasVentasDeHoyCuandoNoSeIndicaLaFecha() throws Exception {
        when(ventaServicio.listarPorFecha(null)).thenReturn(List.of(ventaDePrueba()));

        mockMvc.perform(get("/api/ventas").with(cajero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(8));
    }

    @Test
    void debeListarLasVentasDeLaFechaIndicada() throws Exception {
        when(ventaServicio.listarPorFecha(LocalDate.of(2026, 12, 8))).thenReturn(List.of());

        mockMvc.perform(get("/api/ventas").param("fecha", "2026-12-08").with(cajero()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(ventaServicio).listarPorFecha(LocalDate.of(2026, 12, 8));
    }

    @Test
    void debeResponder400CuandoLaFechaTieneUnFormatoInvalido() throws Exception {
        mockMvc.perform(get("/api/ventas").param("fecha", "08/12/2026").with(cajero()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'fecha' tiene un valor no válido."));
    }

    @Test
    void debeAnularLaVentaYDevolverElMotivoYLaFecha() throws Exception {
        Venta anulada = ventaDePrueba();
        anulada.setEstado(EstadoVenta.ANULADA);
        anulada.setMotivoAnulacion("El cliente se equivocó de plato");
        anulada.setFechaAnulacion(LocalDateTime.of(2026, 12, 9, 14, 10));
        when(ventaServicio.anular(8L, "El cliente se equivocó de plato")).thenReturn(anulada);

        mockMvc.perform(patch("/api/ventas/8/anular")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnulacionRequest("El cliente se equivocó de plato"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.motivoAnulacion").value("El cliente se equivocó de plato"))
                .andExpect(jsonPath("$.fechaAnulacion").value("2026-12-09T14:10:00"));
    }

    @Test
    void debeResponder400CuandoElMotivoDeAnulacionEstaEnBlanco() throws Exception {
        mockMvc.perform(patch("/api/ventas/8/anular")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnulacionRequest(" "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("motivo")));
    }

    @Test
    void debeResponder404AlAnularUnaVentaInexistente() throws Exception {
        when(ventaServicio.anular(99L, "Error de digitación"))
                .thenThrow(new RecursoNoEncontradoException("No existe una venta con el ID 99."));

        mockMvc.perform(patch("/api/ventas/99/anular")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnulacionRequest("Error de digitación"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeResponder422AlAnularUnaVentaYaAnulada() throws Exception {
        when(ventaServicio.anular(8L, "Error de digitación"))
                .thenThrow(new ReglaNegocioException("La venta 8 ya fue anulada."));

        mockMvc.perform(patch("/api/ventas/8/anular")
                        .with(cajero())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnulacionRequest("Error de digitación"))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value("La venta 8 ya fue anulada."));
    }

    private RequestPostProcessor cajero() {
        return user("caja@mermacero.pe").roles("CAJERO");
    }

    private String cuerpoValido() {
        return objectMapper.writeValueAsString(new VentaRequest(List.of(new DetalleVentaRequest(1L, 2))));
    }

    private Venta ventaDePrueba() {
        Usuario cajero = new Usuario("Cajero", "caja@mermacero.pe", "hash", new Rol("CAJERO"));
        Plato plato = new Plato("Lomo saltado", "Platos de fondo", new BigDecimal("28.50"));
        ReflectionTestUtils.setField(plato, "id", 1L);
        VentaDetalle detalle = new VentaDetalle(plato, 2, new BigDecimal("28.50"));
        ReflectionTestUtils.setField(detalle, "id", 3L);
        Venta venta = new Venta(LocalDateTime.of(2026, 12, 9, 13, 45), cajero);
        venta.agregarDetalle(detalle);
        venta.setTotal(new BigDecimal("57.00"));
        ReflectionTestUtils.setField(venta, "id", 8L);
        return venta;
    }
}
