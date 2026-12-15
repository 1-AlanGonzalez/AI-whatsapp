package com.whatsapp.ai.order.exception;

/** La operación no es válida para el estado actual del pedido (HTTP 409). */
public class InvalidOrderStateException extends RuntimeException {
    public InvalidOrderStateException(String message) {
        super(message);
    }
}