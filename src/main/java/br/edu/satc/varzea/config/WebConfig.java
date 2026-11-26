package br.edu.satc.varzea.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

/**
 * Faz os endpoints que devolvem {@code Page<XxxResponse>} gerarem um JSON estável:
 * {@code { "content": [...], "page": { "size", "number", "totalElements", "totalPages" } }}.
 * Os parâmetros de listagem são {@code ?page=0&size=10&sort=nome,asc}.
 */
@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class WebConfig {
}
