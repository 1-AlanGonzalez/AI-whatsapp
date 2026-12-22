package com.whatsapp.ai.payment.service;

import com.whatsapp.ai.payment.dto.CreatePaymentRequest;
import com.whatsapp.ai.payment.dto.PaymentLinkResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import com.whatsapp.ai.order.entity.Order;
import com.whatsapp.ai.order.entity.OrderStatus;
import com.whatsapp.ai.order.repository.OrderRepository;
import com.whatsapp.ai.order.exception.OrderNotFoundException;
import com.whatsapp.ai.payment.entity.Payment;
import com.whatsapp.ai.payment.repository.PaymentRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

/**
 * Se comunica con la API de Mercado Pago (Checkout Pro):
 * - Crea un enlace de pago (POST /checkout/preferences).
 * - Consulta el estado de un pago (GET /v1/payments/{id}).
 */

@Service
public class MercadoPagoService {
    @Value("${mercadopago.notification-url}")
    private String notificationUrl;

    private final RestClient restClient;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public MercadoPagoService(
            @Value("${mercadopago.access-token}") String accessToken,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository
    ) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;

        this.restClient = RestClient.builder()
                .baseUrl("https://api.mercadopago.com")
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + accessToken
                )
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE
                )
                .build();
    }



    @Transactional
    public PaymentLinkResponse createPaymentLink(CreatePaymentRequest request) {

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new OrderNotFoundException(request.orderId()));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Solo se pueden generar pagos para pedidos pendientes"
            );
        }

        if (order.getItems().isEmpty() ||
                order.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "No se puede generar un pago para un pedido vacío"
            );
        }

        List<Map<String, Object>> items = new ArrayList<>();

        order.getItems().forEach(orderItem -> {
            items.add(Map.of(
                    "title", orderItem.getProductName(),
                    "quantity", orderItem.getQuantity(),
                    "unit_price", orderItem.getUnitPrice(),
                    "currency_id", "ARS"
            ));
        });

        Map<String, Object> body = Map.of(
                "items", items,
                "payer", Map.of("email", request.payerEmail()),
                "external_reference", order.getId().toString(),
                "notification_url", notificationUrl
        );

        try {
            PreferenceResponse response = restClient.post()
                    .uri("/checkout/preferences")
                    .body(body)
                    .retrieve()
                    .body(PreferenceResponse.class);

            if (response == null || response.id() == null ||
                    response.initPoint() == null) {
                throw new IllegalStateException(
                        "Mercado Pago devolvió una preferencia incompleta"
                );
            }

            Payment payment = new Payment(
                    order,
                    response.id(),
                    response.initPoint(),
                    "PENDING"
            );

            paymentRepository.save(payment);

            return new PaymentLinkResponse(
                    order.getId(),
                    response.id(),
                    response.initPoint(),
                    "PENDING"
            );

        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "Error de Mercado Pago: HTTP " + e.getStatusCode().value()
                            + " - " + e.getResponseBodyAsString(), e
            );
        }
    }

    private record PreferenceResponse(
            String id,
            @JsonProperty("init_point") String initPoint
    ) {}

    public PaymentStatusResponse getPaymentStatus(String paymentId) {
        MpPayment payment = restClient.get()
                .uri("/v1/payments/{id}", paymentId)
                .retrieve()
                .body(MpPayment.class);

        return new PaymentStatusResponse(
                payment.id(), payment.status(), payment.externalReference());
    }

    private record MpPayment(
            String id,
            String status,
            @JsonProperty("external_reference") String externalReference
    ) {}
    public record PaymentStatusResponse(String paymentId, String status, String orderId) {}
}
