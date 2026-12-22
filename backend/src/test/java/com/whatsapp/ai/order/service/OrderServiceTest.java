
package com.whatsapp.ai.order.service;

import com.whatsapp.ai.catalog.entity.Product;
import com.whatsapp.ai.catalog.repository.ProductRepository;
import com.whatsapp.ai.order.dto.AddItemRequest;
import com.whatsapp.ai.order.entity.Order;
import com.whatsapp.ai.order.entity.OrderItem;
import com.whatsapp.ai.order.repository.OrderRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private Order order;
    private Product product;

    @BeforeEach
    void setUp() {
        order = new Order();

        product = new Product();
        product.setId(1L);
        product.setCategoryId(1L);
        product.setName("Teclado");
        product.setDescription("Teclado mecánico");
        product.setPrice(new BigDecimal("25000.00"));
        product.setAvailable(true);
        product.setStock(10);
    }

    @Test
    void addItemShouldSucceedWhenStockIsSufficient() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AddItemRequest request = new AddItemRequest(1L, 5);

        var result = orderService.addItem(1L, request);

        assertNotNull(result);
        assertEquals(5, order.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("125000.00"), order.getTotal());

        verify(orderRepository).saveAndFlush(order);

    }

    @Test
    void addItemShouldFailWhenQuantityExceedsStock() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));
        AddItemRequest request = new AddItemRequest(1L, 11);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.addItem(1L, request)
        );

        verify(orderRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateItemQuantityShouldFailWhenQuantityExceedsStock() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));
        order.addItem(
                product.getId(),
                product.getName(),
                product.getPrice(),
                2
        );

        OrderItem item = order.getItems().get(0);
        ReflectionTestUtils.setField(item, "id", 1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.updateItemQuantity(1L, 1L, 11)
        );
        verify(orderRepository, never()).saveAndFlush(any());
    }

    @Test
    void addSameProductShouldFailWhenAccumulatedQuantityExceedsStock() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));
        order.addItem(
                product.getId(),
                product.getName(),
                product.getPrice(),
                6
        );

        AddItemRequest request = new AddItemRequest(1L, 5);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.addItem(1L, request)
        );

        assertEquals(6, order.getItems().get(0).getQuantity());

        verify(orderRepository, never()).saveAndFlush(any());
    }
}
