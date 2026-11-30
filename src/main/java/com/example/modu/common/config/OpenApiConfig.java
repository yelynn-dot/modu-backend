package com.example.modu.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI publicApi() {
        return new OpenAPI().info(new Info()
                .title("Modu Backend API")
                .version("v1")
                .description("독립 백엔드의 초기 API. 업무 기능은 아직 구현되지 않았습니다."));
    }
}
