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

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody Map<String, Object> payload) {
        log.info("Webhook recibido: {}", payload);

        if ("payment".equals(payload.get("type"))) {
            Map<?, ?> data = (Map<?, ?>) payload.get("data");
            String paymentId = String.valueOf(data.get("id"));
            log.info("Estado del pago: {}", mercadoPagoService.getPaymentStatus(paymentId));
        }

        return ResponseEntity.ok().build();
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