package com.joao.toolschallenger.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    /** Fuso fixo: as datas da API são LocalDateTime sem zona, no horário de Brasília. */
    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");

    @Bean
    Clock clock() {
        return Clock.system(ZONA);
    }
}
