package com.whatsapp.ai.payment.dto;

// Representa los datos que vamos como respuesta de MP
// Solamente contiene los datos que necesita nuestro sistema
public record PaymentLinkResponse(
        Long orderId,
        String preferenceId,
        String checkoutUrl,
        String status
) {}