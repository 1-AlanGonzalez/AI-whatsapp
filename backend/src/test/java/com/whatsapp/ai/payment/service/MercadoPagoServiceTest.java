
package com.whatsapp.ai.payment.service;

import com.whatsapp.ai.order.entity.Order;
import com.whatsapp.ai.order.entity.OrderStatus;
import com.whatsapp.ai.order.repository.OrderRepository;
import com.whatsapp.ai.payment.entity.Payment;
import com.whatsapp.ai.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MercadoPagoServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentRepository paymentRepository;

    private MercadoPagoService service;

    private Order order;
    private Payment payment;

    @BeforeEach
    void setUp() {
        // Creamos el servicio con dependencias simuladas.
        service = spy(new MercadoPagoService(
                "test-token",
                orderRepository,
                paymentRepository
        ));

        // Simulamos un pedido pendiente.
        order = mock(Order.class);
        when(order.getId()).thenReturn(1L);
        when(order.getStatus()).thenReturn(OrderStatus.PENDING);

        // Creamos un pago asociado al pedido.
        payment = new Payment(
                order,
                "preference-123",
                "https://checkout.mercadopago.com/test",
                "PENDING"
        );

        when(paymentRepository.findByPreferenceIdForUpdate(
                "preference-123"
        )).thenReturn(Optional.of(payment));
    }

    @Test
    void shouldMarkOrderAsPaidWhenPaymentIsApproved() {

        // Simulamos la respuesta de Mercado Pago.
        doReturn(new MercadoPagoService.PaymentStatusResponse(
                "123456",
                "approved",
                "1",
                "preference-123"
        )).when(service).getPaymentStatus("123456");

        when(paymentRepository.findByPaymentId("123456"))
                .thenReturn(Optional.empty());

        service.processPaymentNotification("123456");

        assertEquals("123456", payment.getPaymentId());
        assertEquals("APPROVED", payment.getStatus());

        verify(order).markAsPaid();
    }

    @Test
    void shouldNotProcessTheSameApprovedPaymentTwice() {

        doReturn(new MercadoPagoService.PaymentStatusResponse(
                "123456",
                "approved",
                "1",
                "preference-123"
        )).when(service).getPaymentStatus("123456");

        when(paymentRepository.findByPaymentId("123456"))
                .thenReturn(Optional.empty());

        // Primera notificación.
        service.processPaymentNotification("123456");

        // Segunda notificación duplicada.
        service.processPaymentNotification("123456");

        assertEquals("123456", payment.getPaymentId());
        assertEquals("APPROVED", payment.getStatus());

        // El pedido se marca como pagado una sola vez.
        verify(order, times(1)).markAsPaid();
    }

    @Test
    void shouldAllowPaymentRetryAfterRejection() {

        // Primer intento: rechazado.
        doReturn(new MercadoPagoService.PaymentStatusResponse(
                "123456",
                "rejected",
                "1",
                "preference-123"
        )).when(service).getPaymentStatus("123456");

        service.processPaymentNotification("123456");

        assertEquals("REJECTED", payment.getStatus());
        assertNull(payment.getPaymentId());

        // Segundo intento: aprobado.
        doReturn(new MercadoPagoService.PaymentStatusResponse(
                "789012",
                "approved",
                "1",
                "preference-123"
        )).when(service).getPaymentStatus("789012");

        when(paymentRepository.findByPaymentId("789012"))
                .thenReturn(Optional.empty());

        service.processPaymentNotification("789012");

        assertEquals("789012", payment.getPaymentId());
        assertEquals("APPROVED", payment.getStatus());

        verify(order, times(1)).markAsPaid();
    }
}
