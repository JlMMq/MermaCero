package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.LoteResponse;
import edu.upc.sistemas.mermacero.servicio.LoteServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lotes")
@CrossOrigin(origins = "*")
@Tag(name = "Lotes", description = "Consulta de lotes de insumos y sus vencimientos")
public class LoteController {

    private final LoteServicio loteServicio;

    public LoteController(LoteServicio loteServicio) {
        this.loteServicio = loteServicio;
    }

    @GetMapping
    @Operation(summary = "Listar los lotes con stock de un insumo, incluidos los vencidos")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lotes del insumo ordenados por fecha de vencimiento"),
            @ApiResponse(responseCode = "400", description = "Falta el parámetro insumoId o no es válido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<LoteResponse> listarPorInsumo(
            @Parameter(description = "Identificador del insumo", example = "1")
            @RequestParam Long insumoId) {
        return loteServicio.listarConStockPorInsumo(insumoId).stream().map(LoteResponse::desdeEntidad).toList();
    }

    @GetMapping("/por-vencer")
    @Operation(summary = "Listar los lotes con stock que vencen en los próximos días, incluidos los ya vencidos")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lotes ordenados por fecha de vencimiento"),
            @ApiResponse(responseCode = "400", description = "Número de días negativo o inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<LoteResponse> listarPorVencer(
            @Parameter(description = "Días de anticipación, 0 o más", example = "7")
            @RequestParam(defaultValue = "7") int dias) {
        return loteServicio.listarPorVencer(dias).stream().map(LoteResponse::desdeEntidad).toList();
    }
}
