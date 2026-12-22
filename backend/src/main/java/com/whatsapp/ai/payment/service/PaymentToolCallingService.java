
package com.whatsapp.ai.payment.service;

import com.whatsapp.ai.payment.tool.PaymentTools;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

@Service
public class PaymentToolCallingService {

    private final PaymentTools paymentTools;

    public PaymentToolCallingService(PaymentTools paymentTools) {
        this.paymentTools = paymentTools;
    }

    public List<Map<String, Object>> getToolDefinitions() {
        return List.of(
                Map.of(
                        "type", "function",
                        "function", Map.of(
                                "name", "create_payment_link",
                                "description",
                                "Genera un enlace de pago de Mercado Pago para un pedido pendiente. Usala cuando el cliente termine de realizar su pedido y deba pagar para realizar su pedido. El pedido debe existir y estar confirmado.",
                                "parameters", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "orderId", Map.of(
                                                        "type", "integer",
                                                        "description", "Identificador del pedido"
                                                ),
                                                "payerEmail", Map.of(
                                                        "type", "string",
                                                        "description", "Correo electrónico del pagador"
                                                )
                                        ),
                                        "required", List.of("orderId", "payerEmail")
                                )
                        )
                )
        );
    }

    public PaymentTools.PaymentToolResult execute(
            String toolName,
            JsonNode arguments
    ) {
        if (!"create_payment_link".equals(toolName)) {
            throw new IllegalArgumentException(
                    "Herramienta de pago desconocida: " + toolName
            );
        }

        if (arguments == null
                || !arguments.hasNonNull("orderId")
                || !arguments.hasNonNull("payerEmail")) {
            throw new IllegalArgumentException(
                    "Faltan parámetros para generar el enlace de pago"
            );
        }

        JsonNode orderIdNode = arguments.get("orderId");
        JsonNode emailNode = arguments.get("payerEmail");

        if (!orderIdNode.isIntegralNumber()
                || !orderIdNode.canConvertToLong()
                || !emailNode.isString()
                || emailNode.asText().isBlank()) {
            throw new IllegalArgumentException(
                    "Los parámetros del pago tienen un formato inválido"
            );
        }

        return paymentTools.createPaymentLink(
                orderIdNode.asLong(),
                emailNode.asText()
        );
    }
}
