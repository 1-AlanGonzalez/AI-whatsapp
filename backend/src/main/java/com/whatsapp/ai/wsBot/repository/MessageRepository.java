package com.whatsapp.ai.wsBot.repository;

import com.whatsapp.ai.wsBot.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {
    boolean existsByWaMessageId(String waMessageId);
}