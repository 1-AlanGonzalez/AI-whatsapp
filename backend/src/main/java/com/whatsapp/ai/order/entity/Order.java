package com.whatsapp.ai.order.entity;

import com.whatsapp.ai.order.exception.InvalidOrderStateException;
import com.whatsapp.ai.order.exception.OrderItemNotFoundException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Pedido de un cliente.
 *
 * Ciclo de vida:
 *   PENDING --> PAID        (cuando el pago se aprueba)
 *   PENDING --> CANCELLED   (cancelación manual)
 * PAID y CANCELLED son estados finales.
 *
 * Solo un pedido PENDING admite cambios en sus productos.
 * El total NUNCA se recibe de afuera: se calcula sumando los subtotales.
 */
@Entity
@Table(name = "orders") // "order" es palabra reservada en SQL
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    // ---------- Reglas de negocio ----------

    /** Agrega un producto. Si ya estaba, suma la cantidad en el mismo ítem. */
    public OrderItem addItem(Long productId, String productName,
                             BigDecimal unitPrice, int quantity) {
        assertPending("agregar productos");
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }

        OrderItem item = items.stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElse(null);

        if (item == null) {
            item = new OrderItem();
            item.setOrder(this);
            item.setProductId(productId);
            item.setProductName(productName);
            item.setUnitPrice(unitPrice);
            item.setQuantity(quantity);
            items.add(item);
        } else {
            item.setQuantity(item.getQuantity() + quantity);
        }

        item.recalculateSubtotal();
        recalculateTotal();
        return item;
    }

    /** Quita un ítem por su id. */
    public void removeItem(Long itemId) {
        assertPending("quitar productos");
        boolean removed = items.removeIf(i -> itemId.equals(i.getId()));
        if (!removed) {
            throw new OrderItemNotFoundException(itemId);
        }
        recalculateTotal();
    }

    /** Cambia la cantidad de un ítem (reemplaza el valor actual) y recalcula el total. */
    public void updateItemQuantity(Long itemId, int quantity) {
        assertPending("modificar cantidades");
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor a 0 (para quitar el producto usá DELETE)");
        }

        OrderItem item = items.stream()
                .filter(i -> itemId.equals(i.getId()))
                .findFirst()
                .orElseThrow(() -> new OrderItemNotFoundException(itemId));

        item.setQuantity(quantity);
        item.recalculateSubtotal();
        recalculateTotal();
    }

    /** Total = suma de los subtotales de todos los ítems. */
    public void recalculateTotal() {
        this.total = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** PENDING -> PAID. Lo usará el webhook cuando el pago sea 'approved'. */
    public void markAsPaid() {
        assertPending("marcar como pagado");
        if (items.isEmpty()) {
            throw new InvalidOrderStateException("No se puede pagar un pedido sin productos");
        }
        this.status = OrderStatus.PAID;
    }

    /** PENDING -> CANCELLED. */
    public void cancel() {
        assertPending("cancelar");
        this.status = OrderStatus.CANCELLED;
    }

    private void assertPending(String action) {
        if (status != OrderStatus.PENDING) {
            throw new InvalidOrderStateException(
                    "No se puede " + action + ": el pedido está " + status);
        }
    }

    // ---------- Getters ----------

    public Long getId() { return id; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }
}