package com.whatsapp.ai.order.exception;

/** El ítem buscado no existe dentro del pedido (HTTP 404). */
public class OrderItemNotFoundException extends RuntimeException {
    public OrderItemNotFoundException(Long itemId) {
        super("El pedido no contiene el ítem con id " + itemId);
    }
}
