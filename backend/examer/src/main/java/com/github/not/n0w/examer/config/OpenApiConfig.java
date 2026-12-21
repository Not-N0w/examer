package com.github.not.n0w.examer.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Examer API", version = "0.0.1-SNAPSHOT"),
        servers = @Server(url = "/"),
        security = @SecurityRequirement(name = "JWT")
)
@SecurityScheme(name = "JWT", type = SecuritySchemeType.HTTP, scheme = "bearer")
public class OpenApiConfig {
}
