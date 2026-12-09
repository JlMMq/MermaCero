package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnulacionRequest(

        @Schema(description = "Motivo de la anulación", example = "El cliente se equivocó de plato")
        @NotBlank @Size(max = 200) String motivo
) {
}
