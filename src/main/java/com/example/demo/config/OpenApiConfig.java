package com.example.demo.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API REST - Sistema de Gestión de Residuos Electrónicos (RAEE) y Ventas",
                version = "1.0.0",
                description = "Documentación interactiva OpenAPI 3 / Swagger para la gestión de inventario RAEE, categorías, clientes, ventas con control transaccional de stock y administración de usuarios protegida mediante JWT.",
                contact = @Contact(
                        name = "Equipo Sistema RAEE - UPN ODS 09",
                        email = "soporte@raee.edu.pe"
                ),
                license = @License(name = "Uso Académico / UPN")
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Servidor Local de Desarrollo")
        },
        security = {
                @SecurityRequirement(name = "bearerAuth")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        description = "Autenticación mediante Token JWT. Obtén el token en POST /api/auth/login y pégalo aquí (sin escribir 'Bearer ').",
        scheme = "bearer",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}

