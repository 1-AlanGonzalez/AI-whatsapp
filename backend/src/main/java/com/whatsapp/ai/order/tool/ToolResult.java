package com.whatsapp.ai.order.tool;

import com.whatsapp.ai.order.dto.OrderResponse;

/**
 * Resultado de una tool de pedidos.
 * - success: si la operación se pudo hacer.
 * - message: explicación en texto (la IA se la transmite al cliente).
 * - order: el pedido actualizado (null si hubo error). Incluye el TOTAL ya calculado.
 */
public record ToolResult(boolean success, String message, OrderResponse order) {

    public static ToolResult ok(String message, OrderResponse order) {
        return new ToolResult(true, message, order);
    }

    public static ToolResult error(String message) {
        return new ToolResult(false, message, null);
    }
}