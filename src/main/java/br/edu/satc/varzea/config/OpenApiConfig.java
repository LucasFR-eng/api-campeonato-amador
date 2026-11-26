package br.edu.satc.varzea.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI varzeaOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Várzea API")
                .description("API REST para gestão de campeonatos amadores: campeonatos, times, jogadores, inscrições e partidas.")
                .version("0.0.1"));
    }
}
