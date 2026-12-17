package com.devconnect.DevConnect.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "DevConnect API",
        version = "1.0.0",
        description = "Developer and project APIs for the DevConnect LAB 01 application."
))
public class OpenApiConfig {
}
