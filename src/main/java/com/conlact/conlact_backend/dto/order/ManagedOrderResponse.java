package com.conlact.conlact_backend.dto.order;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Vista de gestión de un pedido para el panel de administración. */
public record ManagedOrderResponse(
        UUID id,
        @JsonProperty("numero_pedido") Long orderNumber,
        @JsonProperty("estado") String status,
        @JsonProperty("metodo_pago") String paymentMethod,
        BigDecimal subtotal,
        @JsonProperty("flete") BigDecimal shippingCost,
        BigDecimal total,
        @JsonProperty("reserva_expira_en") OffsetDateTime expiresAt,
        @JsonProperty("cliente") Customer customer,
        List<Item> items,
        @JsonProperty("metodo_entrega") String deliveryMethod,
        @JsonProperty("direccion_entrega") String deliveryAddress,
        @JsonProperty("notas_cliente") String notes,
        @JsonProperty("creado_en") OffsetDateTime createdAt,
        @JsonProperty("actualizado_en") OffsetDateTime updatedAt
) {
    public record Customer(
            @JsonProperty("nombre") String name,
            @JsonProperty("cedula_ruc") String taxId,
            @JsonProperty("telefono") String phone,
            String email
    ) {}

    public record Item(
            @JsonProperty("producto_id") String productId,
            @JsonProperty("variante_id") String variantId,
            @JsonProperty("nombre") String name,
            @JsonProperty("cantidad") int quantity,
            @JsonProperty("precio") BigDecimal price
    ) {}
}
