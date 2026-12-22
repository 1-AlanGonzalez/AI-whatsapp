
package com.whatsapp.ai.payment;

import com.whatsapp.ai.wsBot.service.OpenAiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PaymentToolCallingIntegrationTest {

    @Autowired
    private OpenAiService openAiService;

    @Test
    void shouldGeneratePaymentLinkUsingToolCalling() {

        // Mensaje que simula al cliente solicitando pagar su pedido.
        String userMessage = """
                Quiero pagar mi pedido número 1.
                Mi correo electrónico es cliente@gmail.com.
                Generame el enlace de pago.
                """;

        // Invocamos el flujo completo de IA y Tool Calling.
        String response = openAiService.generateReply(userMessage);

        // Comprobamos que el modelo haya devuelto una respuesta.
        assertNotNull(response);
        assertFalse(response.isBlank());

        // Mostramos la respuesta para revisar el resultado.
        System.out.println("Respuesta de Ollama: " + response);

        // El modelo debería mencionar el enlace de pago.
        assertTrue(
                response.toLowerCase().contains("http"),
                "La respuesta debería contener el enlace de pago"
        );
    }
}
