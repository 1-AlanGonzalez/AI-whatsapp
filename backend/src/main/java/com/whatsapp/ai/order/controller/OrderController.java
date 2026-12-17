package com.whatsapp.ai.order.controller;

import com.whatsapp.ai.order.dto.AddItemRequest;
import com.whatsapp.ai.order.dto.OrderResponse;
import com.whatsapp.ai.order.dto.UpdateItemQuantityRequest;
import com.whatsapp.ai.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Endpoints REST de pedidos. No tiene lógica: delega todo en OrderService. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** POST /api/orders : crea un pedido vacío. */
    @PostMapping
    public ResponseEntity<OrderResponse> create() {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder());
    }

    /** GET /api/orders/{id} : consulta un pedido con sus ítems y total. */
    @GetMapping("/{orderId}")
    public OrderResponse get(@PathVariable Long orderId) {
        return orderService.getOrder(orderId);
    }

    /** POST /api/orders/{id}/items : agrega un producto. */
    @PostMapping("/{orderId}/items")
    public OrderResponse addItem(@PathVariable Long orderId,
                                 @Valid @RequestBody AddItemRequest request) {
        return orderService.addItem(orderId, request);
    }

    /** DELETE /api/orders/{id}/items/{itemId} : quita un producto. */
    @DeleteMapping("/{orderId}/items/{itemId}")
    public OrderResponse removeItem(@PathVariable Long orderId, @PathVariable Long itemId) {
        return orderService.removeItem(orderId, itemId);
    }

    /** PATCH /api/orders/{id}/items/{itemId} : cambia la cantidad de un producto. */
    @PatchMapping("/{orderId}/items/{itemId}")
    public OrderResponse updateItemQuantity(@PathVariable Long orderId,
                                            @PathVariable Long itemId,
                                            @Valid @RequestBody UpdateItemQuantityRequest request) {
        return orderService.updateItemQuantity(orderId, itemId, request.quantity());
    }

    /** POST /api/orders/{id}/cancel : cancela el pedido. */
    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable Long orderId) {
        return orderService.cancelOrder(orderId);
    }
}