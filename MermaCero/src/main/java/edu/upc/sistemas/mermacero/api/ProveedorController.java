package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.ProveedorRequest;
import edu.upc.sistemas.mermacero.api.dto.ProveedorResponse;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.servicio.ProveedorServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
@CrossOrigin(origins = "*")
@Tag(name = "Proveedores", description = "Proveedores de insumos del restaurante")
public class ProveedorController {

    private final ProveedorServicio proveedorServicio;

    public ProveedorController(ProveedorServicio proveedorServicio) {
        this.proveedorServicio = proveedorServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar un proveedor")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Proveedor registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un proveedor con ese RUC",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ProveedorResponse> registrar(@Valid @RequestBody ProveedorRequest request) {
        Proveedor proveedor = proveedorServicio.registrar(
                request.ruc(), request.razonSocial(), request.telefono(), request.email());
        return ResponseEntity.created(URI.create("/api/proveedores/" + proveedor.getId()))
                .body(ProveedorResponse.desdeEntidad(proveedor));
    }

    @GetMapping
    @Operation(summary = "Listar los proveedores ordenados por razón social")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de proveedores")
    })
    public List<ProveedorResponse> listar() {
        return proveedorServicio.listar().stream().map(ProveedorResponse::desdeEntidad).toList();
    }
}
