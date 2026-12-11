package com.joao.toolschallenger.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("ToolsChallenge — API de Pagamentos")
                .description("Pagamento com cartão, consulta e estorno de transações. "
                        + "Erros seguem o padrão ProblemDetail (RFC 9457).")
                .version("1.0.0"));
    }
}
