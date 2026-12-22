package com.whatsapp.ai.order.service;

import com.whatsapp.ai.catalog.entity.Product;
import com.whatsapp.ai.catalog.repository.ProductRepository;
import com.whatsapp.ai.order.dto.AddItemRequest;
import com.whatsapp.ai.order.dto.OrderResponse;
import com.whatsapp.ai.order.entity.Order;
import com.whatsapp.ai.order.exception.OrderNotFoundException;
import com.whatsapp.ai.order.exception.ProductNotAvailableException;
import com.whatsapp.ai.order.exception.ProductNotFoundException;
import com.whatsapp.ai.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.whatsapp.ai.order.entity.OrderItem;
import com.whatsapp.ai.order.exception.OrderItemNotFoundException;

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
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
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

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ProductNotFoundException(request.productId()));

        if (!product.getAvailable()) {
            throw new ProductNotAvailableException(product.getName());
        }

        // Contempla las unidades que ya están en el pedido.
        int currentQuantity = order.getItems().stream()
                .filter(item -> item.getProductId().equals(product.getId()))
                .mapToInt(OrderItem::getQuantity)
                .sum();

        validateStock(product, currentQuantity + request.quantity());

        order.addItem(product.getId(), product.getName(),
                product.getPrice(), request.quantity());

        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }


    public OrderResponse removeItem(Long orderId, Long itemId) {
        Order order = findOrder(orderId);
        order.removeItem(itemId);
        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }


    public OrderResponse updateItemQuantity(Long orderId, Long itemId, int quantity) {
        Order order = findOrder(orderId);

        OrderItem item = order.getItems().stream()
                .filter(i -> itemId.equals(i.getId()))
                .findFirst()
                .orElseThrow(() -> new OrderItemNotFoundException(itemId));

        Product product = productRepository.findById(item.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(item.getProductId()));

        if (!product.getAvailable()) {
            throw new ProductNotAvailableException(product.getName());
        }

        validateStock(product, quantity);

        order.updateItemQuantity(itemId, quantity);

        return OrderResponse.from(orderRepository.saveAndFlush(order));
    }

    private void validateStock(Product product, int quantity) {
        if (quantity > product.getStock()) {
            throw new IllegalArgumentException(
                    "Stock insuficiente para " + product.getName()
                            + ". Disponible: " + product.getStock()
            );
        }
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