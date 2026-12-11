package edu.upc.sistemas.mermacero.excepcion;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void debeResponder404CuandoNoSeEncuentraElRecurso() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarRecursoNoEncontrado(
                new RecursoNoEncontradoException("No existe un insumo con el ID 5."));

        verificar(respuesta, HttpStatus.NOT_FOUND, "No existe un insumo con el ID 5.");
    }

    @Test
    void debeResponder409CuandoElRecursoEstaDuplicado() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarRecursoDuplicado(
                new RecursoDuplicadoException("Ya existe un insumo con el nombre Papa amarilla."));

        verificar(respuesta, HttpStatus.CONFLICT, "Ya existe un insumo con el nombre Papa amarilla.");
    }

    @Test
    void debeResponder422CuandoSeIncumpleUnaReglaDeNegocio() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarReglaNegocio(
                new ReglaNegocioException("La venta 8 ya fue anulada."));

        verificar(respuesta, HttpStatus.UNPROCESSABLE_ENTITY, "La venta 8 ya fue anulada.");
    }

    @Test
    void debeResponder422CuandoElStockEsInsuficiente() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarReglaNegocio(
                new StockInsuficienteException("Stock insuficiente del insumo Arroz."));

        verificar(respuesta, HttpStatus.UNPROCESSABLE_ENTITY, "Stock insuficiente del insumo Arroz.");
    }

    @Test
    void debeResponder400CuandoLaSolicitudEsInvalida() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarSolicitudInvalida(
                new SolicitudInvalidaException("La fecha inicial no puede ser mayor que la final."));

        verificar(respuesta, HttpStatus.BAD_REQUEST, "La fecha inicial no puede ser mayor que la final.");
    }

    @Test
    void debeUnirLosErroresDeValidacionComoCampoYMensajeSeparadosPorPuntoYComa() throws Exception {
        BindingResult resultado = new BeanPropertyBindingResult(new Object(), "insumoRequest");
        resultado.addError(new FieldError("insumoRequest", "nombre", "no debe estar vacío"));
        resultado.addError(new FieldError("insumoRequest", "stockMinimo", "debe ser mayor o igual que 0"));
        MethodParameter parametro = new MethodParameter(Object.class.getMethod("toString"), -1);

        ResponseEntity<ErrorResponse> respuesta = handler.manejarValidacion(
                new MethodArgumentNotValidException(parametro, resultado));

        verificar(respuesta, HttpStatus.BAD_REQUEST,
                "nombre: no debe estar vacío; stockMinimo: debe ser mayor o igual que 0");
    }

    @Test
    void debeResponder400CuandoElCuerpoNoSePuedeLeer() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarCuerpoIlegible(
                new HttpMessageNotReadableException("JSON malformado", new MockHttpInputMessage(new byte[0])));

        verificar(respuesta, HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es válido.");
    }

    @Test
    void debeResponder400CuandoUnParametroTieneUnTipoIncorrecto() throws Exception {
        MethodParameter parametro = new MethodParameter(Object.class.getMethod("toString"), -1);

        ResponseEntity<ErrorResponse> respuesta = handler.manejarTipoDeParametro(
                new MethodArgumentTypeMismatchException("abc", Long.class, "id", parametro, null));

        verificar(respuesta, HttpStatus.BAD_REQUEST, "El parámetro 'id' tiene un valor no válido.");
    }

    @Test
    void debeResponder400CuandoFaltaUnParametroObligatorio() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarParametroFaltante(
                new MissingServletRequestParameterException("insumoId", "Long"));

        verificar(respuesta, HttpStatus.BAD_REQUEST, "Falta el parámetro insumoId.");
    }

    @Test
    void debeResponder401CuandoLasCredencialesSonIncorrectas() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarCredencialesIncorrectas(
                new BadCredentialsException("Bad credentials"));

        verificar(respuesta, HttpStatus.UNAUTHORIZED, "Credenciales incorrectas.");
    }

    @Test
    void debeResponder403CuandoElUsuarioEstaDesactivado() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarUsuarioDesactivado(
                new DisabledException("User is disabled"));

        verificar(respuesta, HttpStatus.FORBIDDEN, "El usuario está desactivado.");
    }

    @Test
    void debeResponder404CuandoLaRutaNoExiste() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarRutaInexistente(
                new NoResourceFoundException(HttpMethod.GET, "/api/inexistente", "api/inexistente"));

        verificar(respuesta, HttpStatus.NOT_FOUND, "La ruta solicitada no existe.");
    }

    @Test
    void debeResponder405CuandoElMetodoNoEstaPermitido() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarMetodoNoPermitido(
                new HttpRequestMethodNotSupportedException("DELETE"));

        verificar(respuesta, HttpStatus.METHOD_NOT_ALLOWED, "El método DELETE no está permitido para esta ruta.");
    }

    @Test
    void debeResponder500SinExponerElDetalleCuandoOcurreUnErrorInesperado() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarErrorInterno(
                new IllegalStateException("detalle interno que no debe salir"));

        verificar(respuesta, HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor.");
    }

    private void verificar(ResponseEntity<ErrorResponse> respuesta, HttpStatus estado, String mensaje) {
        assertThat(respuesta.getStatusCode()).isEqualTo(estado);
        ErrorResponse cuerpo = respuesta.getBody();
        assertThat(cuerpo).isNotNull();
        assertThat(cuerpo.estado()).isEqualTo(estado.value());
        assertThat(cuerpo.error()).isEqualTo(estado.getReasonPhrase());
        assertThat(cuerpo.mensaje()).isEqualTo(mensaje);
        assertThat(cuerpo.fechaHora()).isBeforeOrEqualTo(LocalDateTime.now());
    }
}
