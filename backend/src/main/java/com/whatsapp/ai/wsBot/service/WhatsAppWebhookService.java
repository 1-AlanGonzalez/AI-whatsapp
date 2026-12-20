package com.whatsapp.ai.wsBot.service;

import com.whatsapp.ai.assistant.service.AssistantService;
import com.whatsapp.ai.wsBot.dto.MessageDTO;
import com.whatsapp.ai.wsBot.entity.Message;
import com.whatsapp.ai.wsBot.repository.MessageRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class WhatsAppWebhookService {
    private final MessageRepository messageRepository;
    private final AssistantService assistantService;
    private final WhatsAppSenderService whatsAppSenderService;
    private final String expectedVerifyToken;
    // Logger para registrar información en la consola o en archivos de registro.
    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    public WhatsAppWebhookService(
        // antes de llamar a el constructor busca el valor de whatsapp.api.verify-token en .env, si no lo encuentra usa "mi-verify-token" como valor por defecto.
        @Value("${whatsapp.api.verify-token:mi-verify-token}") String expectedVerifyToken,
        MessageRepository messageRepository,
        AssistantService assistantService,
        WhatsAppSenderService whatsAppSenderService) {
        this.expectedVerifyToken = expectedVerifyToken;
        this.messageRepository = messageRepository;
        this.assistantService = assistantService;
        this.whatsAppSenderService = whatsAppSenderService;
    }

    public String verifyWebhook(String mode, String challenge, String verifyToken) {
        // comprueba que el modo es "subscribe", que el token de verificación no es nulo y que coincide con el token esperado.
        if ("subscribe".equals(mode)
            && verifyToken != null
            && verifyToken.equals(expectedVerifyToken)) {
                return challenge;
            }
        return null;
    }

    public void processWebhookBody(String entity) {
        if (entity == null || entity.isEmpty()) {
            throw new IllegalArgumentException("Webhook body is empty");
        }
        try {
            // objectmapper traduce el texto entre json y estructura java, pasarlo de JSON a objeto o arbol de java(leer o deslizar) y viceversa.
            // readTree() convierte el String JSON en una estructura de arbol como un arbol de nodos anidadas donde son JsonNode, clase de jackson que representa un nodo
            JsonNode jsonNode = objectMapper.readTree(entity);
            JsonNode messageNode = jsonNode.path("entry").path(0).path("changes").path(0).path("value").path("messages");
            if (messageNode.isArray() && !messageNode.isEmpty()) {
                JsonNode msgNode = messageNode.get(0);
                // comprueba que el nodo text exista y asegurarnos que sea un texto por si nos llegara a mandar otra cosa que no sea un texto, para que no nos de error al intentar acceder a un nodo que no existe.
                if (!msgNode.path("text").isMissingNode()) {
                    String from = msgNode.path("from").asText();
                    String msgId = msgNode.path("id").asText();
                    String msgBody = msgNode.path("text").path("body").asText();
                    log.info("Received message from {}: {} (ID: {})", from, msgBody, msgId);
                    MessageDTO messageDTO = new MessageDTO(from, msgId, msgBody);
                    saveMessage(messageDTO);

                    // Generamos la respuesta usando AssistantService (Ollama + catálogo en PostgreSQL) y la enviamos por WhatsApp.
                    try {
                        // Le pasamos el mensaje a la AI, con el numero para que vea el historial que tuvo con dicho cliente y no pierda el contexto de nada
                        String aiReply = assistantService.reply(from, msgBody);
                        if (aiReply != null && !aiReply.isBlank()) {
                            whatsAppSenderService.sendTextMessage(from, aiReply);
                            saveOutboundMessage(from, aiReply);
                        }
                    } catch (Exception ex) {
                        log.error("Error generating or sending AI reply to {}", from, ex);
                    }
                } else {
                    log.info("Received a message that is not text, ignoring.");
                }
            }
        } catch (Exception e) {
            log.error("Error processing webhook body", e);
            throw new RuntimeException("Error processing webhook body", e);
        }
    }

    // seteamos los valores del objeto MessageDTO en un objeto Message y lo guardamos en la base de datos usando el repositorio.
    private void saveMessage(MessageDTO messageDTO) {
        Message message = new Message();
        message.setWaMessageId(messageDTO.getMsgId());
        message.setSenderPhone(messageDTO.getFrom());
        message.setDirection("INBOUND");
        message.setBody(messageDTO.getMsgBody());
        message.setCreatedAt(Instant.now());

        messageRepository.save(message);
    }

    // seteamos los valores del objeto MessageDTO en un objeto Message y lo guardamos en la base de datos usando el repositorio.
    private void saveOutboundMessage(String toPhone, String body) {
        Message message = new Message();
        message.setWaMessageId("out-" + java.util.UUID.randomUUID());
        message.setSenderPhone(toPhone);
        message.setDirection("OUTBOUND");
        message.setBody(body);
        message.setCreatedAt(Instant.now());

        messageRepository.save(message);
    }
}