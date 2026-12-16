package com.whatsapp.ai;

import com.whatsapp.ai.wsBot.config.OpenAiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
// toma las propiedades de configuracion de OpenAiProperties y las hace disponibles para inyeccion de dependencias
@EnableConfigurationProperties(OpenAiProperties.class)
public class AiApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}