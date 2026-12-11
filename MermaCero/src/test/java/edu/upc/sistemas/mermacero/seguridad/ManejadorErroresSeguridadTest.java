package edu.upc.sistemas.mermacero.seguridad;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ManejadorErroresSeguridadTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private final ManejadorErroresSeguridad manejador = new ManejadorErroresSeguridad(objectMapper);

    @Test
    void debeResponder401ConElErrorResponseCuandoNoHayAutenticacion() throws Exception {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        manejador.commence(new MockHttpServletRequest(), respuesta,
                new InsufficientAuthenticationException("Full authentication is required"));

        assertThat(respuesta.getStatus()).isEqualTo(401);
        assertThat(respuesta.getContentType()).startsWith("application/json");
        assertThat(respuesta.getCharacterEncoding()).isEqualTo("UTF-8");
        JsonNode cuerpo = objectMapper.readTree(respuesta.getContentAsString());
        assertThat(cuerpo.get("estado").asInt()).isEqualTo(401);
        assertThat(cuerpo.get("error").asString()).isEqualTo("Unauthorized");
        assertThat(cuerpo.get("mensaje").asString()).isEqualTo("Debe iniciar sesión para acceder a este recurso.");
        assertThat(cuerpo.get("fechaHora").asString()).isNotBlank();
    }

    @Test
    void debeResponder403ConElErrorResponseCuandoElAccesoEstaDenegado() throws Exception {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        manejador.handle(new MockHttpServletRequest(), respuesta, new AccessDeniedException("Access Denied"));

        assertThat(respuesta.getStatus()).isEqualTo(403);
        assertThat(respuesta.getContentType()).startsWith("application/json");
        JsonNode cuerpo = objectMapper.readTree(respuesta.getContentAsString());
        assertThat(cuerpo.get("estado").asInt()).isEqualTo(403);
        assertThat(cuerpo.get("error").asString()).isEqualTo("Forbidden");
        assertThat(cuerpo.get("mensaje").asString()).isEqualTo("No tiene permisos para acceder a este recurso.");
        assertThat(cuerpo.get("fechaHora").asString()).isNotBlank();
    }
}
