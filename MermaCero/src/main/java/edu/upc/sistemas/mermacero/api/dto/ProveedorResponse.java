package edu.upc.sistemas.mermacero.api.dto;

import edu.upc.sistemas.mermacero.modelo.Proveedor;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProveedorResponse(

        @Schema(description = "Identificador del proveedor", example = "1")
        Long id,

        @Schema(description = "RUC del proveedor", example = "20512345678")
        String ruc,

        @Schema(description = "Razón social del proveedor", example = "Distribuidora Andina S.A.C.")
        String razonSocial,

        @Schema(description = "Teléfono de contacto", example = "987654321")
        String telefono,

        @Schema(description = "Correo electrónico de contacto", example = "ventas@andina.pe")
        String email
) {

    public static ProveedorResponse desdeEntidad(Proveedor proveedor) {
        return new ProveedorResponse(
                proveedor.getId(),
                proveedor.getRuc(),
                proveedor.getRazonSocial(),
                proveedor.getTelefono(),
                proveedor.getEmail());
    }
}
