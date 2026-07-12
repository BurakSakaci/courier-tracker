package com.sakaci.couriertracking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI courierTrackerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Courier Tracker API")
                        .version("v1")
                        .description("""
                                REST API for the Migros courier tracking case. The API accepts courier \
                                location updates, publishes Kafka events, detects Migros store entrances, \
                                and exposes travelled distance calculations.
                                """)
                        .contact(new Contact()
                                .name("Courier Tracker")
                                .email("support@example.com"))
                        .license(new License()
                                .name("Case Study")
                                .url("https://example.com/case-study")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local development")
                ));
    }
}
