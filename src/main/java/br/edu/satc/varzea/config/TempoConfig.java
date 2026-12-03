package br.edu.satc.varzea.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Relógio da aplicação. Injetar um {@link Clock} deixa os testes controlarem o "agora" (ex.: expiração de chaves). */
@Configuration
public class TempoConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
