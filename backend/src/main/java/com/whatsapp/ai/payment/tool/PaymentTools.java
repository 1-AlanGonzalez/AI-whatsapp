
package com.whatsapp.ai.payment.tool;

import com.whatsapp.ai.payment.dto.CreatePaymentRequest;
import com.whatsapp.ai.payment.dto.PaymentLinkResponse;
import com.whatsapp.ai.payment.service.MercadoPagoService;
import org.springframework.stereotype.Component;

// La responsabilidad de esta clase es recibir el orderId y payerEmail (podría modificarse y ser DNI, o numero de tel.)
// Construye el CreatePaymentRequest
// Delega la operación a MercadoPagoService
// Devuelve el resultado sin propagar excepciones hacia Ollama

@Component
public class PaymentTools {

    private final MercadoPagoService mercadoPagoService;

    public PaymentTools(MercadoPagoService mercadoPagoService) {
        this.mercadoPagoService = mercadoPagoService;
    }

    public PaymentToolResult createPaymentLink(Long orderId, String payerEmail) {
        try {
            PaymentLinkResponse payment =
                    mercadoPagoService.createPaymentLink(
                            new CreatePaymentRequest(orderId, payerEmail)
                    );

            return new PaymentToolResult(
                    true,
                    "Enlace de pago generado correctamente",
                    payment
            );

        } catch (RuntimeException e) {
            return new PaymentToolResult(
                    false,
                    e.getMessage(),
                    null
            );
        }
    }

    public record PaymentToolResult(
            boolean success,
            String message,
            PaymentLinkResponse payment
    ) {}
}
