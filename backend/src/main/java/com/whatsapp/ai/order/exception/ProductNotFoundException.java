package com.whatsapp.ai.order.exception;

/** El producto pedido no existe en el catálogo (HTTP 404). */
public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(Long productId) {
        super("No existe el producto con id " + productId);
    }
}