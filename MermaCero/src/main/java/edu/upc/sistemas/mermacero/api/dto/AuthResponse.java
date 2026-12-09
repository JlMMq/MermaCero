package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

public record AuthResponse(

        @Schema(description = "Token JWT para las siguientes peticiones", example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,

        @Schema(description = "Tipo de token", example = "Bearer")
        String tipo,

        @Schema(description = "Correo electrónico del usuario", example = "admin@mermacero.pe")
        String email,

        @Schema(description = "Nombre del usuario", example = "Administrador")
        String nombre,

        @Schema(description = "Rol del usuario", example = "ADMINISTRADOR")
        String rol
) {

    public static AuthResponse desdeEntidad(Usuario usuario, String token) {
        return new AuthResponse(
                token,
                "Bearer",
                usuario.getEmail(),
                usuario.getNombre(),
                usuario.getRol().getNombre());
    }
}
