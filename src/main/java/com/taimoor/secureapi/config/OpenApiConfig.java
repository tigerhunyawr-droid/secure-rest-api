package com.taimoor.secureapi.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI metadata and the API-key scheme shown in Swagger UI. */
@Configuration
@SecurityScheme(
        name = "ApiKeyAuth",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = "X-API-Key",
        description = "Send your API key in the X-API-Key header. Dev key: dev-secret-key-change-me"
)
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Secure REST API")
                        .version("1.0.0")
                        .description("""
                                Production-ready REST API template: pagination, filtering and \
                                search, Bean Validation, API-key authentication, per-key rate \
                                limiting, RFC 7807 error responses and request tracing. \
                                Built with Spring Boot 3.3 and Java 17.""")
                        .contact(new Contact().name("Taimoor"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080")
                                .description("Local development")));
    }
}
