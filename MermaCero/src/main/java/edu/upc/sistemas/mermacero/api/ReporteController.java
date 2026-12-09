package edu.upc.sistemas.mermacero.api;

import edu.upc.sistemas.mermacero.api.dto.ErrorResponse;
import edu.upc.sistemas.mermacero.api.dto.ReporteMermasResponse;
import edu.upc.sistemas.mermacero.api.dto.ResumenMermasMesResponse;
import edu.upc.sistemas.mermacero.servicio.MermaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reportes")
@CrossOrigin(origins = "*")
@Tag(name = "Reportes", description = "Reportes de mermas para administradores")
public class ReporteController {

    private final MermaServicio mermaServicio;

    public ReporteController(MermaServicio mermaServicio) {
        this.mermaServicio = mermaServicio;
    }

    @GetMapping("/mermas")
    @Operation(summary = "Reporte de mermas de un rango de fechas, agrupado por insumo y motivo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reporte de mermas del rango"),
            @ApiResponse(responseCode = "400", description = "Fechas ausentes, con formato inválido o fecha inicial mayor que la final",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Solo el administrador puede ver los reportes",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ReporteMermasResponse reportarMermas(
            @Parameter(description = "Fecha inicial inclusive, yyyy-MM-dd", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive, yyyy-MM-dd", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ReporteMermasResponse.desdeReporte(mermaServicio.reportar(desde, hasta));
    }

    @GetMapping("/mermas/mes-actual")
    @Operation(summary = "Costo total de las mermas del mes en curso")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resumen del mes en curso"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador puede ver los reportes",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResumenMermasMesResponse resumirMesActual() {
        return ResumenMermasMesResponse.desdeResumen(mermaServicio.resumirMesActual());
    }
}
