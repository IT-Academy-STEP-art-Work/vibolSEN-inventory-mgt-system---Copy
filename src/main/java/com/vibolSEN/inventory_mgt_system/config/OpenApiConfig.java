package com.vibolSEN.inventory_mgt_system.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("VibolSen Inventory Management & POS REST API")
                        .version("1.0.0")
                        .description("Comprehensive REST API for Inventory Tracking, Unified Product Catalog, Multi-Payment POS Checkout, Customer CRM & Loyalty Points, Persistent Held Carts, Inbound Shipments & Receiving, and Stock Audit Movements.")
                        .contact(new Contact()
                                .name("VibolSen Dev Team")
                                .email("dev@vibolsen-ims.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://springdoc.org")));
    }
}
