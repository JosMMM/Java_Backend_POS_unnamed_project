package com.jmmm.pos_project;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {
    
    @Bean
    public OpenAPI customOpenApi(){

        return new OpenAPI().info(new Info()
            .title("API backend del proyecto POS sin nombre aun, 2026")
            .version("0.1")
            .summary("Version preeliminar solamente con un par de endpoints para catalogo hasta el momento")
            .contact(new Contact().name("JMMM")));
    }
}
