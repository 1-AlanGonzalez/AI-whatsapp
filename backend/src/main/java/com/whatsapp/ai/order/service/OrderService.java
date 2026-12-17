package com.whatsapp.ai.order.service;

import com.whatsapp.ai.order.dto.AddItemRequest;
import com.whatsapp.ai.order.dto.OrderResponse;
import com.whatsapp.ai.order.entity.Order;
import com.whatsapp.ai.order.exception.OrderNotFoundException;
import com.whatsapp.ai.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de pedidos. Busca el pedido, le pide a la entidad que
 * aplique la regla y guarda.
 *
 * @Transactional es necesario porque open-in-view está en false: la lista
 * de ítems (carga perezosa) solo se puede leer con la transacción abierta,
 * y OrderResponse.from(...) la lee.
 */
@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /** Crea un pedido vacío en estado PENDING. */
    public OrderResponse createOrder() {
        return OrderResponse.from(orderRepository.save(new Order()));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        return OrderResponse.from(findOrder(orderId));
    }

    public OrderResponse addItem(Long orderId, AddItemRequest request) {
        Order order = findOrder(orderId);
        // TODO: reemplazar por productService.findById(request.productId())
        // y usar el nombre y el precio reales del producto.
        order.addItem(request.productId(), request.productName(),
                request.unitPrice(), request.quantity());
        // saveAndFlush fuerza el INSERT ahora, así la respuesta ya trae el id del ítem.
        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }

    public OrderResponse removeItem(Long orderId, Long itemId) {
        Order order = findOrder(orderId);
        order.removeItem(itemId);
        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }

    public OrderResponse updateItemQuantity(Long orderId, Long itemId, int quantity) {
        Order order = findOrder(orderId);
        order.updateItemQuantity(itemId, quantity);
        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }

    public OrderResponse cancelOrder(Long orderId) {
        Order order = findOrder(orderId);
        order.cancel();
        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}