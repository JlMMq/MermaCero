package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

public record UsuarioResponse(

        @Schema(description = "Identificador del usuario", example = "1")
        Long id,

        @Schema(description = "Nombre completo del usuario", example = "María Quispe")
        String nombre,

        @Schema(description = "Email del usuario", example = "maria@mermacero.pe")
        String email,

        @Schema(description = "Nombre del rol", example = "CAJERO")
        String rol,

        @Schema(description = "Indica si el usuario puede iniciar sesión", example = "true")
        boolean activo
) {

    public static UsuarioResponse desdeEntidad(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getRol().getNombre(),
                usuario.isActivo());
    }
}
