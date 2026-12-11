package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ProveedorRequest;
import edu.upc.sistemas.mermacero.config.SecurityConfig;
import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.seguridad.JwtService;
import edu.upc.sistemas.mermacero.seguridad.ManejadorErroresSeguridad;
import edu.upc.sistemas.mermacero.seguridad.UsuarioDetailsService;
import edu.upc.sistemas.mermacero.servicio.ProveedorServicio;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProveedorController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class})
class ProveedorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProveedorServicio proveedorServicio;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void debeRegistrarUnProveedorYResponder201ConLaUbicacion() throws Exception {
        when(proveedorServicio.registrar("20512345678", "Distribuidora Andina S.A.C.", "987654321", "ventas@andina.pe"))
                .thenReturn(proveedorDePrueba(3L));

        mockMvc.perform(post("/api/proveedores")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("20512345678")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/proveedores/3"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.ruc").value("20512345678"))
                .andExpect(jsonPath("$.razonSocial").value("Distribuidora Andina S.A.C."))
                .andExpect(jsonPath("$.telefono").value("987654321"))
                .andExpect(jsonPath("$.email").value("ventas@andina.pe"));
    }

    @Test
    void debeResponder400CuandoElRucNoTieneOnceDigitos() throws Exception {
        mockMvc.perform(post("/api/proveedores")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("2051234567")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("ruc")));
    }

    @Test
    void debeResponder409CuandoElRucYaEstaRegistrado() throws Exception {
        when(proveedorServicio.registrar("20512345678", "Distribuidora Andina S.A.C.", "987654321", "ventas@andina.pe"))
                .thenThrow(new RecursoDuplicadoException("Ya existe un proveedor con el RUC 20512345678."));

        mockMvc.perform(post("/api/proveedores")
                        .with(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("20512345678")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un proveedor con el RUC 20512345678."));
    }

    @Test
    void debeListarLosProveedores() throws Exception {
        when(proveedorServicio.listar()).thenReturn(List.of(proveedorDePrueba(3L)));

        mockMvc.perform(get("/api/proveedores").with(administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].razonSocial").value("Distribuidora Andina S.A.C."));
    }

    private RequestPostProcessor administrador() {
        return user("admin@mermacero.pe").roles("ADMINISTRADOR");
    }

    private String cuerpo(String ruc) {
        return objectMapper.writeValueAsString(
                new ProveedorRequest(ruc, "Distribuidora Andina S.A.C.", "987654321", "ventas@andina.pe"));
    }

    private Proveedor proveedorDePrueba(Long id) {
        Proveedor proveedor = new Proveedor("20512345678", "Distribuidora Andina S.A.C.");
        proveedor.setTelefono("987654321");
        proveedor.setEmail("ventas@andina.pe");
        ReflectionTestUtils.setField(proveedor, "id", id);
        return proveedor;
    }
}
