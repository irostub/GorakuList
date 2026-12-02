package me.nirobase.goraku.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {
    @Bean
    public OpenAPI gorakuOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Goraku API")
                        .description("한국 오락실 찾기 서비스 JSON API")
                        .version("v1"));
    }
}
