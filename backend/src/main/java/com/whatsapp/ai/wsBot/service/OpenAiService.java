package com.whatsapp.ai.wsBot.service;

import com.whatsapp.ai.wsBot.config.OpenAiProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

@Service
public class OpenAiService {

    // instrucciones base para el modelo de IA, para que genere respuestas claras y breves, evitando bloques largos o formato pesado que cueste leer en el celular
    private static final String SYSTEM_PROMPT = """
            Sos un asistente útil para WhatsApp. Respondé de forma clara, breve y natural,
            evitando bloques largos o formato pesado que cueste leer en el celular.
            """;

    // RestClient es una clase que facilita la comunicación con servicios web RESTful, permitiendo enviar solicitudes HTTP y recibir respuestas de manera sencilla.
    private final RestClient restClient;
    
    // OpenAiProperties es una clase que encapsula las propiedades de configuración necesarias para interactuar con la API de OpenAI, como la clave de API, el modelo a utilizar y la URL base del servicio.
    private final OpenAiProperties properties;

    // Cuando se crea el service, le pasa automaticamente el objeto openAiProperties ya cargado con los datos de configuracion de application.yaml, como apiKey, modelo y baseUrl.
    public OpenAiService(OpenAiProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey()) // le pasa la apiKey en el header de autorizacion para que OpenAI sepa que tiene permiso para usar la API
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE) // el formato que le manda es JSON
                .build();
    }

    // Metodo que va a generar el texto de respuesta a partir del mensaje del usuario, usando la API de OpenAI/Ollama.
    // Arma el payload con el modelo, el prompt del sistema y el mensaje del usuario, hace la llamada a la API y devuelve el texto de respuesta.
    // en JSON
    public String generateReply(String userMessage) {
        // Diccionario que representa la estructura de datos que se enviará a la API de OpenAI. Contiene el modelo a utilizar y una lista de mensajes, incluyendo un mensaje del sistema con instrucciones y el mensaje del usuario.
        Map<String, Object> payload = Map.of(
                "model", properties.model(),
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", userMessage)
                )
        );

        // Aca sucede la comunicacion con la API de OpenAi/Ollama, se hace la llamada POST con el payload y se espera la respuesta en formato JSON.
        JsonNode response = restClient.post()
                .uri("/chat/completions") // endpoint de la API de OpenAI para generar respuestas de chat.
                .body(payload) // el contenido del mensaje que se envia a la API, en este caso el payload que contiene el modelo y los mensajes.
                .retrieve() // envia la solicitud y espera la respuesta
                .body(JsonNode.class); // convierte la respuesta en un objeto JsonNode para poder acceder a los datos de manera estructurada.

        if (response == null) {
            throw new IllegalStateException("El proveedor de IA devolvió una respuesta vacía");
        }

        JsonNode contentNode = response.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
            throw new IllegalStateException("No se encontró texto en la respuesta de la IA");
        }

        // Devuelve el contenido de la respuesta de la IA, eliminando espacios en blanco al inicio y al final.
        return contentNode.asText().trim();
    }
}