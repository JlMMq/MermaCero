package edu.upc.sistemas.mermacero.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MermaCero API")
                        .version("1.0.0")
                        .description("API REST para controlar el inventario, las recetas, las ventas y las mermas de un restaurante.")
                        .contact(new Contact()
                                .name("Equipo MermaCero - Grupo 02 UPC")
                                .url("https://github.com/JlMMq/MermaCero")))
                .servers(List.of(new Server().url("http://localhost:8080").description("Servidor local")))
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .tags(List.of(
                        new Tag()
                                .name("Autenticación")
                                .description("Inicio de sesión y generación del token JWT"),
                        new Tag()
                                .name("Insumos")
                                .description("Catálogo de insumos del restaurante"),
                        new Tag()
                                .name("Platos")
                                .description("Carta de platos del restaurante"),
                        new Tag()
                                .name("Proveedores")
                                .description("Proveedores de insumos del restaurante"),
                        new Tag()
                                .name("Compras")
                                .description("Compras de insumos a proveedores, registradas por lotes"),
                        new Tag()
                                .name("Ventas")
                                .description("Registro de ventas con descuento automático de insumos"),
                        new Tag()
                                .name("Usuarios")
                                .description("Gestión de usuarios y roles, solo para administradores"),
                        new Tag()
                                .name("Lotes")
                                .description("Consulta de lotes de insumos y sus vencimientos"),
                        new Tag()
                                .name("Mermas")
                                .description("Registro de mermas y pérdidas de insumos por lote"),
                        new Tag()
                                .name("Reportes")
                                .description("Reportes de mermas para administradores")));
    }
}
