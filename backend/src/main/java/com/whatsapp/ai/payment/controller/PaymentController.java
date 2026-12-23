package com.whatsapp.ai.payment.controller;

import com.whatsapp.ai.payment.dto.CreatePaymentRequest;
import com.whatsapp.ai.payment.dto.PaymentLinkResponse;
import com.whatsapp.ai.payment.service.MercadoPagoService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);
    private final MercadoPagoService mercadoPagoService;

    public PaymentController(MercadoPagoService mercadoPagoService) {
        this.mercadoPagoService = mercadoPagoService;
    }

    // Extrae el identificador.
    // Llama al servicio.
    // Devuelve HTTP 200 si se procesa correctamente.
    // Devuelve HTTP 500 si ocurre un error, permitiendo que Mercado Pago reintente la notificación.
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody Map<String, Object> payload) {
        log.info("Webhook recibido de Mercado Pago");

        try {
            // Verificamos que la notificación corresponda a un pago.
            if (!"payment".equals(payload.get("type"))) {
                return ResponseEntity.ok().build();
            }

            // Extraemos el ID del pago informado por Mercado Pago.
            Object dataObject = payload.get("data");

            if (!(dataObject instanceof Map<?, ?> data)
                    || data.get("id") == null) {
                log.warn("Notificación recibida sin ID de pago");
                return ResponseEntity.badRequest().build();
            }

            String paymentId = String.valueOf(data.get("id"));

            // Delegamos la verificación y actualización al servicio.
            mercadoPagoService.processPaymentNotification(paymentId);

            log.info("Notificación de pago procesada correctamente: {}", paymentId);

            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("Error al procesar la notificación de Mercado Pago", e);

            // Respondemos con error para que Mercado Pago pueda reintentar.
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping
    public ResponseEntity<PaymentLinkResponse> createPayment(
            @Valid @RequestBody CreatePaymentRequest request) {
        return ResponseEntity.ok(
                mercadoPagoService.createPaymentLink(request)
        );
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<MercadoPagoService.PaymentStatusResponse> getStatus(
            @PathVariable String paymentId) {
        return ResponseEntity.ok(mercadoPagoService.getPaymentStatus(paymentId));
    }
}