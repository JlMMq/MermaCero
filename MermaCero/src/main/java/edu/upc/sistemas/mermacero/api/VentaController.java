package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.AnulacionRequest;
import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.VentaRequest;
import edu.upc.sistemas.mermacero.api.dto.VentaResponse;
import edu.upc.sistemas.mermacero.modelo.Venta;
import edu.upc.sistemas.mermacero.servicio.ItemVenta;
import edu.upc.sistemas.mermacero.servicio.VentaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/ventas")
@CrossOrigin(origins = "*")
@Tag(name = "Ventas", description = "Registro de ventas con descuento automático de insumos")
public class VentaController {

    private final VentaServicio ventaServicio;

    public VentaController(VentaServicio ventaServicio) {
        this.ventaServicio = ventaServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar una venta y descontar los insumos por lotes que vencen primero")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Venta registrada y stock descontado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos, venta sin platos o plato repetido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe alguno de los platos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Plato inactivo, plato sin receta o stock insuficiente",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<VentaResponse> registrar(@Valid @RequestBody VentaRequest request,
                                                   Authentication authentication) {
        List<ItemVenta> items = request.detalles().stream()
                .map(detalle -> new ItemVenta(detalle.platoId(), detalle.cantidad()))
                .toList();
        Venta venta = ventaServicio.registrar(items, authentication.getName());
        return ResponseEntity.created(URI.create("/api/ventas/" + venta.getId()))
                .body(VentaResponse.desdeEntidad(venta));
    }

    @PatchMapping("/{id}/anular")
    @Operation(summary = "Anular una venta del día y devolver los insumos a sus lotes")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Venta anulada y stock restituido"),
            @ApiResponse(responseCode = "400", description = "Motivo ausente o mayor a 200 caracteres",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe la venta",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "La venta ya está anulada o es de un día anterior",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public VentaResponse anular(@PathVariable Long id, @Valid @RequestBody AnulacionRequest request) {
        return VentaResponse.desdeEntidad(ventaServicio.anular(id, request.motivo()));
    }

    @GetMapping
    @Operation(summary = "Listar las ventas de un día, hoy por defecto")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ventas del día"),
            @ApiResponse(responseCode = "400", description = "Fecha con formato inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<VentaResponse> listar(
            @Parameter(description = "Fecha de las ventas en formato yyyy-MM-dd", example = "2026-12-09")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ventaServicio.listarPorFecha(fecha).stream().map(VentaResponse::desdeEntidad).toList();
    }
}
