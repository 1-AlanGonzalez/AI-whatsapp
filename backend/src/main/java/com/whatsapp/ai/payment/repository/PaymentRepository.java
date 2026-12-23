
package com.whatsapp.ai.payment.repository;

import com.whatsapp.ai.payment.entity.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Busca los pagos asociados a un pedido.
    List<Payment> findByOrderId(Long orderId);

    // Busca un pago por su preferencia de Mercado Pago.
    Optional<Payment> findByPreferenceId(String preferenceId);

    // Busca si una transacción de Mercado Pago ya fue registrada.
    Optional<Payment> findByPaymentId(String paymentId);

    // Bloquea el registro del pago mientras se procesa el webhook.
    // También carga el pedido asociado para poder actualizarlo.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Payment p
            JOIN FETCH p.order
            WHERE p.preferenceId = :preferenceId
            """)
    Optional<Payment> findByPreferenceIdForUpdate(
            @Param("preferenceId") String preferenceId
    );
}
