package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.MermaRequest;
import edu.upc.sistemas.mermacero.api.dto.MermaResponse;
import edu.upc.sistemas.mermacero.modelo.Merma;
import edu.upc.sistemas.mermacero.servicio.MermaServicio;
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
@RequestMapping("/api/mermas")
@CrossOrigin(origins = "*")
@Tag(name = "Mermas", description = "Registro de mermas y pérdidas de insumos por lote")
public class MermaController {

    private final MermaServicio mermaServicio;

    public MermaController(MermaServicio mermaServicio) {
        this.mermaServicio = mermaServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar una merma y descontarla del lote")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Merma registrada y stock descontado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe el lote",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "La cantidad supera el stock disponible del lote",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<MermaResponse> registrar(@Valid @RequestBody MermaRequest request,
                                                   Authentication authentication) {
        Merma merma = mermaServicio.registrar(
                request.loteId(), request.cantidad(), request.motivo(), authentication.getName());
        return ResponseEntity.created(URI.create("/api/mermas/" + merma.getId()))
                .body(MermaResponse.desdeEntidad(merma));
    }

    @GetMapping
    @Operation(summary = "Listar las mermas de un día, hoy por defecto")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Mermas del día"),
            @ApiResponse(responseCode = "400", description = "Fecha con formato inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<MermaResponse> listar(
            @Parameter(description = "Fecha de las mermas en formato yyyy-MM-dd", example = "2026-12-09")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return mermaServicio.listarPorFecha(fecha).stream().map(MermaResponse::desdeEntidad).toList();
    }
}
