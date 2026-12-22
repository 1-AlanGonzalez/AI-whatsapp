
package com.whatsapp.ai.payment.entity;

import com.whatsapp.ai.order.entity.Order;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "preference_id", nullable = false, unique = true)
    private String preferenceId;

    @Column(name = "checkout_url", nullable = false, columnDefinition = "TEXT")
    private String checkoutUrl;

    @Column(name = "payment_id", unique = true)
    private String paymentId;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Payment() {
    }

    public Payment(Order order, String preferenceId,
                   String checkoutUrl, String status) {
        this.order = order;
        this.preferenceId = preferenceId;
        this.checkoutUrl = checkoutUrl;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public Order getOrder() {
        return order;
    }

    public String getPreferenceId() {
        return preferenceId;
    }

    public String getCheckoutUrl() {
        return checkoutUrl;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
