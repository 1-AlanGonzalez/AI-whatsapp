package com.whatsapp.ai.wsBot.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

// Service que habla con la API de WhatsApp para enviar mensajes de texto a través de la plataforma de WhatsApp Business.
@Service
public class WhatsAppSenderService {

    private final RestClient restClient;
    private final String phoneNumberId;

    public WhatsAppSenderService(
            @Value("${whatsapp.api.base-url}") String baseUrl,
            @Value("${whatsapp.api.access-token}") String accessToken,
            @Value("${whatsapp.api.phone-number-id}") String phoneNumberId
    ) {
        this.phoneNumberId = phoneNumberId;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    // Metodo que envia un mensaje de texto a un numero de telefono especifico a traves de la API de WhatsApp.
    public void sendTextMessage(String toPhone, String messageText) {
        String normalizedPhone = normalizeArgentinaPhone(toPhone);

        //Arma el payload con la estructura que requiere la Api de whatsapp para enviar un mensaje de texto, incluyendo el numero de telefono normalizado y el contenido del mensaje.
        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "recipient_type", "individual",
                "to", normalizedPhone,
                "type", "text",
                "text", Map.of(
                        "preview_url", false, // Indica que no se debe generar una vista previa de enlaces en el mensaje.
                        "body", messageText // El contenido del mensaje de texto que se enviará al usuario.
                )
        );

        restClient.post() // Realiza una solicitud POST a la API de WhatsApp para enviar el mensaje de texto, utilizando el payload previamente armado y el ID del número de teléfono configurado en la aplicación.
                .uri("/{phoneNumberId}/messages", phoneNumberId) // Construye la URI de la solicitud utilizando el ID del número de teléfono configurado en la aplicación.
                .body(payload) // Establece el cuerpo de la solicitud con el payload que contiene la información del mensaje de texto a enviar.
                .retrieve() // Realiza la solicitud y espera la respuesta de la API de WhatsApp.
                .toBodilessEntity(); // Indica que no se espera un cuerpo de respuesta, ya que la API de WhatsApp no devuelve contenido en la respuesta para esta operación.
    }

    // Metodo que normaliza el numero de telefono de Argentina, eliminando el prefijo "549" si esta presente y reemplazandolo por "54".
    private String normalizeArgentinaPhone(String phone) {
        if (phone != null && phone.startsWith("549") && phone.length() > 3) {
            return "54" + phone.substring(3);
        }
        return phone;
    }
}