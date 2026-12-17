package com.whatsapp.ai.order.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Cuerpo para agregar un producto a un pedido.
 *
 * TODO: cuando exista Product (tarea del compañero), quitar productName y
 * unitPrice: el servicio los debe buscar por productId. El precio no puede
 * venir del cliente.
 */
public record AddItemRequest(
        @NotNull Long productId,
        @NotBlank String productName,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal unitPrice,
        @Positive int quantity
) {}