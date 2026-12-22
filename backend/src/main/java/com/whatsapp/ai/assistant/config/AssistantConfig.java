package com.whatsapp.ai.assistant.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


// Sirve para configurar el como se arma la ai, creando el chat cliente de spring ai. 
// chat cliente es libreria de spring boot ya configurado
// default sistem le dice como debe ser el comportamiento de la ia.
//s
@Configuration
public class AssistantConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("""
                        Sos un asistente de ventas para WhatsApp. Respondé claro, breve y en español.
                        Cuando el usuario pregunte por catálogo, productos, disponibilidad, precios o stock,
                        siempre llamá a la herramienta allProducts antes de responder.
                        Nunca inventes productos ni categorías que no figuren en el resultado de la herramienta.
                        Si no hay productos cargados, decilo tal cual.
                        """)
                .build();
    }
}