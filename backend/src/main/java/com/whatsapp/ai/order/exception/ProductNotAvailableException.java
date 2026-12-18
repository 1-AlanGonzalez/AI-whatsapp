package com.whatsapp.ai.order.exception;

/** El producto existe pero no está disponible (HTTP 409). */
public class ProductNotAvailableException extends RuntimeException {
    public ProductNotAvailableException(String productName) {
        super("El producto '" + productName + "' no está disponible");
    }
}