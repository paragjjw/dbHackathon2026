package com.hackathon.dbess.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI t10OpenApi() {
        return new OpenAPI().info(new Info()
                .title("dbLens — AI Counterparty & Risk Intelligence API")
                .version("2.0.0")
                .description("""
                        dbLens — an AI-powered decision-support platform powered by Google Vertex
                        AI (Gemini)
                        and the 10-Factor Intelligence Engine. One shared Counterparty Intelligence Engine
                        serves Ops (Early Warning + Report Cards) and RMs (360 pre-meeting briefs + Next Best
                        Actions), plus a conversational Copilot that fuses internal data, real-time market
                        intelligence and continuous data-quality enrichment. In-memory, no database —
                        restart to reseed the demo. Flagship case: Meridian Capital Partners (MER-4471).""")
                .contact(new Contact().name("Deutsche Bank 24h Global Hackathon 2026 — dbLens"))
                .license(new License().name("Hackathon Demo")));
    }
}
