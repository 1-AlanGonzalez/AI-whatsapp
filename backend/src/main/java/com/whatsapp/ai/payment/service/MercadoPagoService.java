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
import org.springframework.web.client.RestClientException;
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

        // Validamos que el ID sea numérico.
        if (paymentId == null || !paymentId.matches("\\d+")) {
            throw new IllegalArgumentException(
                    "El ID del pago debe ser un número válido"
            );
        }

        try {
            // Consultamos el pago directamente a Mercado Pago.
            MpPayment payment = restClient.get()
                    .uri("/v1/payments/{id}", paymentId)
                    .retrieve()
                    .body(MpPayment.class);

            // Comprobamos que la respuesta tenga los datos necesarios.
            if (payment == null
                    || payment.id() == null
                    || payment.status() == null
                    || payment.externalReference() == null
                    || payment.preferenceId() == null) {

                throw new IllegalStateException(
                        "Mercado Pago devolvió información incompleta del pago"
                );
            }

            return new PaymentStatusResponse(
                    payment.id(),
                    payment.status(),
                    payment.externalReference(),
                    payment.preferenceId()
            );

        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "Error al consultar el pago en Mercado Pago: HTTP "
                            + e.getStatusCode().value(), e
            );

        } catch (RestClientException e) {
            throw new IllegalStateException(
                    "No se pudo establecer comunicación con Mercado Pago", e
            );
        }
    }

    private record MpPayment(
            String id,
            String status,
            @JsonProperty("external_reference") String externalReference,
            @JsonProperty("order") String order,
            @JsonProperty("payment_method_id") String paymentMethodId,
            @JsonProperty("preference_id") String preferenceId
    ) {}

    public record PaymentStatusResponse(
            String paymentId,
            String status,
            String orderId,
            String preferenceId
    ) {}

    // Esta implementación comprueba que el pago exista en la BD
    // Comprueba que corresponda al pedido correcto
    // Evita procesar dos veces la misma transacción
    // Evita asociar otra transacción a un pago que ya tiene una
    // Actualiza el pedido únicamente cuando MercadoPago informa "approved"
    @Transactional
    public void processPaymentNotification(String paymentId) {

        // 1. Consultamos el estado real del pago en Mercado Pago.
        PaymentStatusResponse mpPayment = getPaymentStatus(paymentId);

        // 2. Buscamos la preferencia local y bloqueamos el registro.
        Payment payment = paymentRepository
                .findByPreferenceIdForUpdate(mpPayment.preferenceId())
                .orElseThrow(() -> new IllegalStateException(
                        "No existe un pago asociado a la preferencia: "
                                + mpPayment.preferenceId()
                ));

        // 3. Verificamos que el pedido coincida.
        if (!payment.getOrder().getId().toString()
                .equals(mpPayment.orderId())) {
            throw new IllegalStateException(
                    "El pedido informado por Mercado Pago no coincide"
            );
        }

        // 4. Si el pago ya está aprobado, no volvemos a procesarlo.
        if ("APPROVED".equals(payment.getStatus())) {
            return;
        }

        // 5. Si esta transacción ya fue registrada, no la repetimos.
        if (mpPayment.paymentId().equals(payment.getPaymentId())) {
            return;
        }

        // 6. Solamente procesamos como pago definitivo una transacción aprobada.
        if (!"approved".equalsIgnoreCase(mpPayment.status())) {

            // Registramos el estado informado, pero dejamos paymentId libre
            // para permitir un nuevo intento de pago.
            payment.setStatus(mpPayment.status().toUpperCase());
            return;
        }

        // 7. Evitamos asociar una transacción que ya pertenece a otro pago.
        if (paymentRepository.findByPaymentId(mpPayment.paymentId()).isPresent()) {
            throw new IllegalStateException(
                    "La transacción ya está asociada a otro registro de pago"
            );
        }

        // 8. Verificamos que el pedido todavía pueda pasar a PAID.
        if (payment.getOrder().getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "El pedido no está pendiente y no puede marcarse como pagado"
            );
        }

        // 9. Registramos la transacción aprobada.
        payment.setPaymentId(mpPayment.paymentId());
        payment.setStatus("APPROVED");

        // 10. Actualizamos el pedido.
        payment.getOrder().markAsPaid();
    }
}
