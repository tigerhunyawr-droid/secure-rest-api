package com.taimoor.secureapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Secure REST API — a production-ready API template.
 *
 * <p>Features: API-key authentication, per-key rate limiting, pagination,
 * filtering and search, Bean Validation, RFC 7807 error responses, request
 * tracing, security headers and OpenAPI/Swagger documentation.
 */
@SpringBootApplication
public class SecureApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecureApiApplication.class, args);
    }
}
