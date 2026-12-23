
package com.whatsapp.ai.order.entity;

import com.whatsapp.ai.payment.entity.Payment;
import com.whatsapp.ai.payment.repository.PaymentRepository;
import com.whatsapp.ai.payment.service.MercadoPagoService;
import com.whatsapp.ai.order.repository.OrderRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "mercadopago.access-token=test-token",
        "mercadopago.notification-url=https://example.com/webhook"
})
@AutoConfigureMockMvc
@Transactional
class PaymentWebhookIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockitoSpyBean
    private MercadoPagoService mercadoPagoService;

    private Long orderId;

    private static final String PREFERENCE_ID = "preference-test-123";
    private static final String PAYMENT_ID = "195958183917";

    @BeforeEach
    void setUp() {

        // Creamos un pedido real.
        Order order = new Order();

        // Agregamos un producto para que pueda pagarse.
        order.addItem(
                1L,
                "Producto de prueba",
                new BigDecimal("1000.00"),
                1
        );

        order = orderRepository.saveAndFlush(order);
        orderId = order.getId();

        // Asociamos una preferencia de pago al pedido.
        Payment payment = new Payment(
                order,
                PREFERENCE_ID,
                "https://example.com/checkout",
                "PENDING"
        );

        paymentRepository.saveAndFlush(payment);
    }

    @Test
    void shouldMarkOrderAsPaidWhenWebhookReceivesApprovedPayment()
            throws Exception {

        // Simulamos la respuesta de la API de Mercado Pago.
        doReturn(new MercadoPagoService.PaymentStatusResponse(
                PAYMENT_ID,
                "approved",
                orderId.toString(),
                PREFERENCE_ID
        )).when(mercadoPagoService).getPaymentStatus(PAYMENT_ID);

        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "payment",
                                    "data": {
                                        "id": "%s"
                                    }
                                }
                                """.formatted(PAYMENT_ID)))
                .andExpect(status().isOk());

        // Comprobamos que se actualizaron ambos registros.
        Payment payment = paymentRepository
                .findByPreferenceId(PREFERENCE_ID)
                .orElseThrow();

        Order order = orderRepository.findById(orderId)
                .orElseThrow();

        assertEquals("APPROVED", payment.getStatus());
        assertEquals(PAYMENT_ID, payment.getPaymentId());
        assertEquals(OrderStatus.PAID, order.getStatus());
    }

    @Test
    void shouldNotProcessSameWebhookTwice() throws Exception {

        doReturn(new MercadoPagoService.PaymentStatusResponse(
                PAYMENT_ID,
                "approved",
                orderId.toString(),
                PREFERENCE_ID
        )).when(mercadoPagoService).getPaymentStatus(PAYMENT_ID);

        String payload = """
                {
                    "type": "payment",
                    "data": {
                        "id": "%s"
                    }
                }
                """.formatted(PAYMENT_ID);

        // Primera notificación.
        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        // Segunda notificación duplicada.
        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        Payment payment = paymentRepository
                .findByPreferenceId(PREFERENCE_ID)
                .orElseThrow();

        Order order = orderRepository.findById(orderId)
                .orElseThrow();

        assertEquals("APPROVED", payment.getStatus());
        assertEquals(PAYMENT_ID, payment.getPaymentId());
        assertEquals(OrderStatus.PAID, order.getStatus());
    }

    @Test
    void shouldIgnoreNotificationsThatAreNotPayments()
            throws Exception {

        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "merchant_order",
                                    "data": {
                                        "id": "12345"
                                    }
                                }
                                """))
                .andExpect(status().isOk());

        Payment payment = paymentRepository
                .findByPreferenceId(PREFERENCE_ID)
                .orElseThrow();

        Order order = orderRepository.findById(orderId)
                .orElseThrow();

        assertEquals("PENDING", payment.getStatus());
        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void shouldReturnBadRequestWhenPaymentIdIsMissing()
            throws Exception {

        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "payment",
                                    "data": {}
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
