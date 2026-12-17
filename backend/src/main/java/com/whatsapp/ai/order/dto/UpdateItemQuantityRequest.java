package com.whatsapp.ai.order.dto;

import jakarta.validation.constraints.Positive;

/** Cuerpo para cambiar la cantidad de un ítem ya agregado al pedido. */
public record UpdateItemQuantityRequest(
        @Positive int quantity
) {}