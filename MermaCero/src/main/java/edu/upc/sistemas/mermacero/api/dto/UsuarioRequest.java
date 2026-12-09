package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(

        @Schema(description = "Nombre completo del usuario", example = "María Quispe")
        @NotBlank @Size(max = 100) String nombre,

        @Schema(description = "Email único con el que inicia sesión", example = "maria@mermacero.pe")
        @NotBlank @Email @Size(max = 120) String email,

        @Schema(description = "Contraseña de al menos 8 caracteres; obligatoria al crear y, al editar, vacía o nula para no cambiarla", example = "clave1234")
        @Size(min = 8, max = 72) String password,

        @Schema(description = "Nombre del rol: ADMINISTRADOR, COCINERO o CAJERO", example = "CAJERO")
        @NotBlank @Size(max = 30) String rol,

        @Schema(description = "Indica si el usuario puede iniciar sesión", example = "true")
        @NotNull Boolean activo
) {
}
