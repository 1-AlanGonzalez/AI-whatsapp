package com.whatsapp.ai.order.dto;

import com.whatsapp.ai.order.entity.OrderItem;

import java.math.BigDecimal;

/** Un producto dentro de un pedido, tal como lo devuelve la API. */
public record OrderItemResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal subtotal
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getId(), item.getProductId(), item.getProductName(),
                item.getUnitPrice(), item.getQuantity(), item.getSubtotal());
    }
}