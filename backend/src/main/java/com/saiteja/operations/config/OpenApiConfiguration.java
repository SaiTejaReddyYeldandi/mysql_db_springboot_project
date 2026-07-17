package com.saiteja.operations.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI operationsPlatformOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Operations Platform API")
            .description("Employee, department, product, server and asynchronous scan operations")
            .version("v1")
            .contact(new Contact().name("Sai Teja Reddy Yeldandi")));
    }
}

