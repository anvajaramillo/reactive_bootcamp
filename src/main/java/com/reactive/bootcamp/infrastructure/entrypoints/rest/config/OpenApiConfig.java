package com.reactive.bootcamp.infrastructure.entrypoints.rest.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Bootcamp API",
        version = "1.0.0",
        description = "Manages the bootcamps and their associated capacities"))
public class OpenApiConfig {
}