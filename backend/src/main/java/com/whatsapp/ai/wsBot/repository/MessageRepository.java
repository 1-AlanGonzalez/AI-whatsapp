package com.whatsapp.ai.wsBot.repository;

import com.whatsapp.ai.wsBot.entity.Message;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {
    boolean existsByWaMessageId(String waMessageId);

    List<Message> findAllBySenderPhone(String senderPhone);

    // Accede al historial de mensajes de un telefono pero de manera ordenada, del mas viejo al mas nuevo.
    List<Message> findAllBySenderPhoneOrderByCreatedAtAscIdAsc(String senderPhone);
}