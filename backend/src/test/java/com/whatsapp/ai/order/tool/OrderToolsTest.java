package com.whatsapp.ai.order.tool;

import com.whatsapp.ai.order.dto.AddItemRequest;
import com.whatsapp.ai.order.dto.OrderResponse;
import com.whatsapp.ai.order.entity.OrderStatus;
import com.whatsapp.ai.order.exception.InvalidOrderStateException;
import com.whatsapp.ai.order.exception.ProductNotAvailableException;
import com.whatsapp.ai.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderToolsTest {

    @Mock
    OrderService orderService;

    @InjectMocks
    OrderTools tools;

    private OrderResponse pedido(String total) {
        return new OrderResponse(1L, OrderStatus.PENDING, new BigDecimal(total), Instant.now(), List.of());
    }

    @Test
    void agregarProductoDevuelveElPedidoConElTotal() {
        when(orderService.addItem(eq(1L), any(AddItemRequest.class))).thenReturn(pedido("3000.00"));

        ToolResult result = tools.addItem(1L, 10L, 2);

        assertTrue(result.success());
        assertEquals(new BigDecimal("3000.00"), result.order().total());
    }

    @Test
    void productoNoDisponibleDevuelveUnMensajeEnVezDeLanzarExcepcion() {
        when(orderService.addItem(eq(1L), any(AddItemRequest.class)))
                .thenThrow(new ProductNotAvailableException("Pizza"));

        ToolResult result = tools.addItem(1L, 10L, 2);

        assertFalse(result.success());
        assertTrue(result.message().contains("no está disponible"));
    }

    @Test
    void pedidoCanceladoDevuelveError() {
        when(orderService.updateItemQuantity(1L, 5L, 2))
                .thenThrow(new InvalidOrderStateException("No se puede modificar: el pedido está CANCELLED"));

        ToolResult result = tools.updateItemQuantity(1L, 5L, 2);

        assertFalse(result.success());
        assertTrue(result.message().contains("CANCELLED"));
    }

    @Test
    void cantidadInvalidaNoLlegaAlServicio() {
        assertFalse(tools.addItem(1L, 10L, 0).success());
        assertFalse(tools.addItem(1L, 10L, 999).success());
        assertFalse(tools.updateItemQuantity(1L, 5L, -3).success());

        verifyNoInteractions(orderService);
    }
}