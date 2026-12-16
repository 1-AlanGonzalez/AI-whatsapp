package com.whatsapp.ai.wsBot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
// caja con datos de configuracion de OpenAI, como apiKey, modelo y baseUrl
// le dice a spring que cuando arranque busque en aplicationyaml lo relacionado con openai y lo mapee a esta clase para poder inyectarlo en otras clases
@ConfigurationProperties(prefix = "openai")
public record OpenAiProperties(
        String apiKey,
        String model,
        String baseUrl
) {
}