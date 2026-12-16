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

import java.util.List;
import java.util.Map;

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

    public MercadoPagoService(
            @Value("${mercadopago.access-token}") String accessToken
    ) {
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

        System.out.println("Token length: " + accessToken.length()
                + " starts: " + accessToken.substring(0, 8));
    }



    public PaymentLinkResponse createPaymentLink(CreatePaymentRequest request) {

        Map<String, Object> item = Map.of(
                "title", request.title(),
                "quantity", 1,
                "unit_price", request.amount(),
                "currency_id", "ARS"
        );

        Map<String, Object> body = Map.of(
                "items", List.of(item),
                "payer", Map.of("email", request.payerEmail()),
                "external_reference", request.orderId(),
                "notification_url", notificationUrl
        );

        try {
            PreferenceResponse response = restClient.post()
                    .uri("/checkout/preferences")
                    .body(body)
                    .retrieve()
                    .body(PreferenceResponse.class);

            return new PaymentLinkResponse(
                    request.orderId(),
                    response.initPoint(),
                    "pending"
            );
        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "Error de Mercado Pago: HTTP " + e.getStatusCode().value()
                            + " - " + e.getResponseBodyAsString(), e);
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
