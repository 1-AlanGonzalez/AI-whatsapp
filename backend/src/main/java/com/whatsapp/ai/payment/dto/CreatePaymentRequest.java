package com.whatsapp.ai.payment.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

// Representa el cuerpo que recibirá el backend para generar un enlace de pago
// title: nombre del producto o servicio
// amount: importe que se cobrará
// payerEmail: correo del comprador

public record CreatePaymentRequest(
        @NotBlank String orderId,
        @NotBlank String title,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotBlank @Email String payerEmail
) {}