package edu.upc.sistemas.mermacero.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProveedorRequest(

        @Schema(description = "RUC único de 11 dígitos", example = "20512345678")
        @NotBlank @Pattern(regexp = "\\d{11}") String ruc,

        @Schema(description = "Razón social del proveedor", example = "Distribuidora Andina S.A.C.")
        @NotBlank @Size(max = 150) String razonSocial,

        @Schema(description = "Teléfono de contacto", example = "987654321")
        @Size(max = 20) String telefono,

        @Schema(description = "Correo electrónico de contacto", example = "ventas@andina.pe")
        @Email @Size(max = 120) String email
) {
}
