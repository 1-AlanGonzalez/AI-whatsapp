package com.whatsapp.ai.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Cuerpo para agregar un producto a un pedido. El nombre y el precio salen del catálogo. */
public record AddItemRequest(
        @NotNull Long productId,
        @Positive int quantity
) {}