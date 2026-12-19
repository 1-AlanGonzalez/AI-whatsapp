package com.whatsapp.ai.order.tool;

import com.whatsapp.ai.order.dto.AddItemRequest;
import com.whatsapp.ai.order.dto.OrderResponse;
import com.whatsapp.ai.order.exception.*;
import com.whatsapp.ai.order.service.OrderService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Herramientas que la IA puede llamar para gestionar pedidos.
 *
 * Reglas de diseño:
 *  - No tiene lógica de negocio: delega todo en OrderService.
 *  - El modelo NUNCA manda precios ni calcula totales: el backend lo hace.
 *  - Nunca lanza excepciones hacia el modelo: devuelve un ToolResult con
 *    un mensaje claro para que la IA se lo explique al cliente.
 *
 * Se registra en el ChatClient con .defaultTools(orderTools).
 */
@Component
public class OrderTools {

    /** Tope razonable por línea, para frenar errores del modelo o pedidos absurdos. */
    private static final int MAX_QUANTITY = 50;

    private final OrderService orderService;

    public OrderTools(OrderService orderService) {
        this.orderService = orderService;
    }

    @Tool(description = "Crea un pedido nuevo y vacío. Usala solo si el cliente todavía "
            + "no tiene un pedido pendiente. Devuelve el id del pedido (orderId), "
            + "que hay que usar en el resto de las herramientas.")
    public ToolResult createOrder() {
        return run("Pedido creado", orderService::createOrder);
    }

    @Tool(description = "Agrega un producto al pedido. Si el producto ya estaba, suma la cantidad. "
            + "Verifica que el producto exista y esté disponible. "
            + "No hace falta indicar el precio: lo toma el sistema del catálogo.")
    public ToolResult addItem(
            @ToolParam(description = "Id del pedido") Long orderId,
            @ToolParam(description = "Id del producto del catálogo") Long productId,
            @ToolParam(description = "Cantidad a agregar, entre 1 y 50") int quantity) {

        String invalid = validateQuantity(quantity);
        if (invalid != null) return ToolResult.error(invalid);

        return run("Producto agregado",
                () -> orderService.addItem(orderId, new AddItemRequest(productId, quantity)));
    }

    @Tool(description = "Cambia la cantidad de un producto que YA está en el pedido. "
            + "La cantidad nueva reemplaza a la anterior (no se suma). "
            + "Para sacar el producto por completo usá removeItem.")
    public ToolResult updateItemQuantity(
            @ToolParam(description = "Id del pedido") Long orderId,
            @ToolParam(description = "Id de la línea del pedido: es el campo 'id' dentro de 'items' "
                    + "del pedido. NO es el id del producto") Long itemId,
            @ToolParam(description = "Cantidad nueva total, entre 1 y 50") int quantity) {

        String invalid = validateQuantity(quantity);
        if (invalid != null) return ToolResult.error(invalid);

        return run("Cantidad actualizada",
                () -> orderService.updateItemQuantity(orderId, itemId, quantity));
    }

    @Tool(description = "Quita un producto del pedido por completo, sin importar la cantidad. "
            + "Para bajar solo algunas unidades usá updateItemQuantity.")
    public ToolResult removeItem(
            @ToolParam(description = "Id del pedido") Long orderId,
            @ToolParam(description = "Id de la línea del pedido: es el campo 'id' dentro de 'items'. "
                    + "NO es el id del producto") Long itemId) {

        return run("Producto quitado", () -> orderService.removeItem(orderId, itemId));
    }

    @Tool(description = "Consulta el pedido: productos, cantidades, subtotales y el TOTAL. "
            + "El total lo calcula el sistema: siempre usá ese valor y nunca lo calcules vos.")
    public ToolResult getOrder(
            @ToolParam(description = "Id del pedido") Long orderId) {

        return run("Pedido consultado", () -> orderService.getOrder(orderId));
    }

    @Tool(description = "Cancela el pedido. Es definitivo: usala solo si el cliente lo confirmó claramente.")
    public ToolResult cancelOrder(
            @ToolParam(description = "Id del pedido") Long orderId) {

        return run("Pedido cancelado", () -> orderService.cancelOrder(orderId));
    }

    // ---------- Helpers ----------

    private String validateQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            return "La cantidad debe estar entre 1 y " + MAX_QUANTITY;
        }
        return null;
    }

    /** Ejecuta la operación y traduce las excepciones de negocio a un ToolResult de error. */
    private ToolResult run(String okMessage, Supplier<OrderResponse> action) {
        try {
            return ToolResult.ok(okMessage, action.get());
        } catch (OrderNotFoundException
                 | OrderItemNotFoundException
                 | ProductNotFoundException
                 | ProductNotAvailableException
                 | InvalidOrderStateException
                 | IllegalArgumentException e) {
            return ToolResult.error(e.getMessage());
        }
    }
}