package com.whatsapp.ai.order.exception;

/** El pedido buscado no existe (HTTP 404). */
public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(Long orderId) {
        super("No existe el pedido con id " + orderId);
    }
}
