package com.whatsapp.ai.wsBot.controller;


import com.whatsapp.ai.wsBot.service.WhatsAppWebhookService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final WhatsAppWebhookService whatsappWebhookService;

    public WebhookController(WhatsAppWebhookService whatsappWebhookService) {
        this.whatsappWebhookService = whatsappWebhookService;
    }

    // Endpoint el cual meta verifica que el URL existe y responda bien, el servidor sea nuestro y 
    // que el token de verificación sea correcto. Esto es para que WhatsApp pueda verificar que el webhook/URL es válido.
    // Los 3 parametros que pasan en el get son:
    // hub.mode: el modo de verificación, que debe ser "subscribe" para indicar que se está suscribiendo al webhook. osea que verifica que el webhook es válido.
    // hub.challenge: un valor aleatorio que WhatsApp envía para que el servidor lo devuelva tal cual, para confirmar que el servidor es nuestro y que responde correctamente.
    // hub.verify_token: el token de verificación que se debe comparar con el token que tenemos configurado en nuestro servidor para asegurarnos de que la solicitud proviene de 
    // WhatsApp y no de un tercero.
    // Su uso es cuando configuramos el webhook en la pagina de meta/whatsapp y meta manda un GET a nuestro endpoint para verificar que el webhook es válido y que el servidor responde 
    // correctamente.
    @GetMapping
    public ResponseEntity<String> verifyWebhook(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.challenge", required = false) String challenge,
            @RequestParam(name = "hub.verify_token", required = false) String verifyToken) {
        
        try {
            String verifiedChallenge = whatsappWebhookService.verifyWebhook(mode, challenge, verifyToken);
            if (verifiedChallenge != null) {
                return ResponseEntity.ok(verifiedChallenge); // .ok retorna 200 ok.
            }
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid verify token"); // FORBIDDEN retorna 403.
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error verifying webhook: " + e.getMessage()); // INTERNAL_SERVER_ERROR retorna 500.
        }
        
    }

    @PostMapping
    public ResponseEntity<String> receiveWebhook(@RequestBody String entity) {
        try {
            whatsappWebhookService.processWebhookBody(entity);
            return ResponseEntity.ok("EVENT_RECEIVED"); // .ok retorna 200 ok.
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing webhook: " + e.getMessage()); 
            // INTERNAL_SERVER_ERROR retorna 500.
        }
    }
    
}