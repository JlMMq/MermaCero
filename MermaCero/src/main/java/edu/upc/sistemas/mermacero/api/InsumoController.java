package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.InsumoRequest;
import edu.upc.sistemas.mermacero.api.dto.InsumoResponse;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.servicio.InsumoServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/insumos")
@CrossOrigin(origins = "*")
@Tag(name = "Insumos", description = "Catálogo de insumos del restaurante")
public class InsumoController {

    private final InsumoServicio insumoServicio;

    public InsumoController(InsumoServicio insumoServicio) {
        this.insumoServicio = insumoServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar un insumo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Insumo registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un insumo con ese nombre",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<InsumoResponse> registrar(@Valid @RequestBody InsumoRequest request) {
        Insumo insumo = insumoServicio.registrar(
                request.nombre(), request.unidadMedida(), request.categoria(), request.stockMinimo());
        return ResponseEntity.created(URI.create("/api/insumos/" + insumo.getId()))
                .body(InsumoResponse.desdeEntidad(insumo));
    }

    @GetMapping
    @Operation(summary = "Listar los insumos ordenados por nombre")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de insumos")
    })
    public List<InsumoResponse> listar() {
        return insumoServicio.listar().stream().map(InsumoResponse::desdeEntidad).toList();
    }

    @GetMapping("/alertas-stock")
    @Operation(summary = "Listar los insumos con stock igual o menor al mínimo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Insumos en alerta ordenados por nombre")
    })
    public List<InsumoResponse> listarAlertasStock() {
        return insumoServicio.listarAlertasStock().stream().map(InsumoResponse::desdeEntidad).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un insumo por su ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Insumo encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe el insumo",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public EntityModel<InsumoResponse> buscarPorId(@PathVariable Long id) {
        Insumo insumo = insumoServicio.buscarPorId(id);
        return EntityModel.of(InsumoResponse.desdeEntidad(insumo),
                linkTo(methodOn(InsumoController.class).buscarPorId(id)).withSelfRel(),
                linkTo(methodOn(InsumoController.class).listar()).withRel("insumos"),
                linkTo(methodOn(InsumoController.class).listarAlertasStock()).withRel("alertas"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un insumo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Insumo actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe el insumo",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un insumo con ese nombre",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public InsumoResponse actualizar(@PathVariable Long id, @Valid @RequestBody InsumoRequest request) {
        Insumo insumo = insumoServicio.actualizar(
                id, request.nombre(), request.unidadMedida(), request.categoria(), request.stockMinimo());
        return InsumoResponse.desdeEntidad(insumo);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un insumo sin lotes ni recetas")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Insumo eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe el insumo",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "El insumo tiene lotes o forma parte de una receta",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        insumoServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
