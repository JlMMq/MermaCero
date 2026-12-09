package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @Schema(description = "Correo electrónico del usuario", example = "admin@mermacero.pe")
        @NotBlank @Email String email,

        @Schema(description = "Contraseña del usuario", example = "contraseña-segura")
        @NotBlank String password
) {
}
