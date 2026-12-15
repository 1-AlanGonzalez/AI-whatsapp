package com.whatsapp.ai.order.repository;

import com.whatsapp.ai.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla orders. JpaRepository ya trae save, findById, etc. */
public interface OrderRepository extends JpaRepository<Order, Long> {
}