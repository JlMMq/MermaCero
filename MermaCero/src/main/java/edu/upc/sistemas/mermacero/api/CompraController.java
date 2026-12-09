package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.CompraRequest;
import edu.upc.sistemas.mermacero.api.dto.CompraResponse;
import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.modelo.Compra;
import edu.upc.sistemas.mermacero.servicio.CompraServicio;
import edu.upc.sistemas.mermacero.servicio.ItemCompra;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/compras")
@CrossOrigin(origins = "*")
@Tag(name = "Compras", description = "Compras de insumos a proveedores, registradas por lotes")
public class CompraController {

    private final CompraServicio compraServicio;

    public CompraController(CompraServicio compraServicio) {
        this.compraServicio = compraServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar una compra por lotes")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Compra registrada, lotes creados y stock actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o fecha de vencimiento pasada",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe el proveedor o alguno de los insumos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CompraResponse> registrar(@Valid @RequestBody CompraRequest request,
                                                    Authentication authentication) {
        List<ItemCompra> items = request.lotes().stream()
                .map(lote -> new ItemCompra(
                        lote.insumoId(), lote.cantidad(), lote.costoUnitario(), lote.fechaVencimiento()))
                .toList();
        Compra compra = compraServicio.registrar(
                request.proveedorId(), request.fecha(), items, authentication.getName());
        return ResponseEntity.created(URI.create("/api/compras/" + compra.getId()))
                .body(CompraResponse.desdeEntidad(compra));
    }
}
