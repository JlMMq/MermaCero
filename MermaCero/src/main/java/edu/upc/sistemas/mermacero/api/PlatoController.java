package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.PlatoRequest;
import edu.upc.sistemas.mermacero.api.dto.PlatoResponse;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.servicio.PlatoServicio;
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
@RequestMapping("/api/platos")
@CrossOrigin(origins = "*")
@Tag(name = "Platos", description = "Carta de platos del restaurante")
public class PlatoController {

    private final PlatoServicio platoServicio;

    public PlatoController(PlatoServicio platoServicio) {
        this.platoServicio = platoServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar un plato")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Plato registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o precio menor o igual que 0",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un plato con ese nombre",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<PlatoResponse> registrar(@Valid @RequestBody PlatoRequest request) {
        Plato plato = platoServicio.registrar(request.nombre(), request.categoria(), request.precioVenta());
        return ResponseEntity.created(URI.create("/api/platos/" + plato.getId()))
                .body(PlatoResponse.desdeEntidad(plato));
    }

    @GetMapping
    @Operation(summary = "Listar los platos de la carta ordenados por nombre")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de platos")
    })
    public List<PlatoResponse> listar() {
        return platoServicio.listar().stream().map(PlatoResponse::desdeEntidad).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un plato por su ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Plato encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe el plato",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public EntityModel<PlatoResponse> buscarPorId(@PathVariable Long id) {
        Plato plato = platoServicio.buscarPorId(id);
        return EntityModel.of(PlatoResponse.desdeEntidad(plato),
                linkTo(methodOn(PlatoController.class).buscarPorId(id)).withSelfRel(),
                linkTo(methodOn(PlatoController.class).listar()).withRel("platos"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un plato")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Plato actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o precio menor o igual que 0",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe el plato",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un plato con ese nombre",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public PlatoResponse actualizar(@PathVariable Long id, @Valid @RequestBody PlatoRequest request) {
        Plato plato = platoServicio.actualizar(id, request.nombre(), request.categoria(), request.precioVenta());
        return PlatoResponse.desdeEntidad(plato);
    }
}
