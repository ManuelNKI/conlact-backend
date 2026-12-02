package com.conlact.conlact_backend.service;

import com.conlact.conlact_backend.dto.order.ManagedOrderDetail;
import com.conlact.conlact_backend.dto.order.ManagedOrderPage;
import com.conlact.conlact_backend.dto.order.ManagedOrderResponse;
import com.conlact.conlact_backend.dto.order.OrderStatusUpdateRequest;
import com.conlact.conlact_backend.entity.AuditLog;
import com.conlact.conlact_backend.entity.Order;
import com.conlact.conlact_backend.entity.OrderItem;
import com.conlact.conlact_backend.entity.enums.OrderStatus;
import com.conlact.conlact_backend.exception.BadRequestException;
import com.conlact.conlact_backend.exception.ResourceNotFoundException;
import com.conlact.conlact_backend.repository.AuditLogRepository;
import com.conlact.conlact_backend.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Consultas de gestión de pedidos para el panel de administración (listado con búsqueda y detalle con historial). */
@Service
@RequiredArgsConstructor
public class OrderManagementService {

    static final int PAGE_SIZE = 20;

    private final OrderRepository orderRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public ManagedOrderPage list(String status, String search, int page) {
        String query = search == null ? "" : search.trim();
        if (query.length() > 150) {
            throw new BadRequestException("Búsqueda demasiado larga.");
        }
        OrderStatus filter = status == null || status.isBlank() ? null : OrderStatusUpdateRequest.parseStatus(status);
        List<Order> all = filter != null
                ? orderRepository.findByStatusOrderByCreatedAtDesc(filter)
                : orderRepository.findAllByOrderByCreatedAtDesc();

        String needle = query.toLowerCase(Locale.ROOT);
        List<Order> matching = needle.isEmpty() ? all : all.stream().filter(o -> matches(o, needle)).toList();

        int safePage = Math.max(1, page);
        int from = Math.min((safePage - 1) * PAGE_SIZE, matching.size());
        int to = Math.min(from + PAGE_SIZE, matching.size());
        List<ManagedOrderResponse> rows = matching.subList(from, to).stream().map(OrderManagementService::toManaged).toList();
        int pages = (int) Math.ceil(matching.size() / (double) PAGE_SIZE);
        return new ManagedOrderPage(rows, matching.size(), safePage, pages);
    }

    @Transactional(readOnly = true)
    public ManagedOrderDetail detail(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con ID: " + id));

        List<ManagedOrderDetail.Event> events = new ArrayList<>();
        for (AuditLog log : auditLogRepository.findByEntityNameAndEntityIdOrderByCreatedAtDesc("orders", id.toString())) {
            events.add(new ManagedOrderDetail.Event(
                    value(log.getOldData(), "status"),
                    value(log.getNewData(), "status"),
                    value(log.getNewData(), "notas_administrativas") == null ? "" : value(log.getNewData(), "notas_administrativas"),
                    log.getCreatedAt(),
                    log.getActorUserId() != null ? log.getActorUserId().toString() : "system"));
        }
        events.add(new ManagedOrderDetail.Event(null, "pending", "Pedido creado y existencias reservadas.",
                order.getCreatedAt(), "guest"));
        return new ManagedOrderDetail(toManaged(order), events);
    }

    private static boolean matches(Order o, String needle) {
        return contains(o.getId() == null ? null : o.getId().toString(), needle)
                || contains(o.getCustomerName(), needle)
                || contains(o.getCustomerTaxId(), needle)
                || contains(o.getCustomerEmail(), needle)
                || contains(o.getCustomerPhone(), needle)
                || contains(o.getOrderNumber() == null ? null : o.getOrderNumber().toString(), needle);
    }

    private static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String value(java.util.Map<String, Object> data, String key) {
        Object v = data == null ? null : data.get(key);
        return v == null ? null : v.toString();
    }

    static ManagedOrderResponse toManaged(Order o) {
        List<ManagedOrderResponse.Item> items = o.getItems().stream().map(OrderManagementService::toItem).toList();
        return new ManagedOrderResponse(
                o.getId(), o.getOrderNumber(), o.getStatus().name(),
                "transferencia",
                o.getSubtotal(), o.getShippingCost(), o.getTotal(), o.getExpiresAt(),
                new ManagedOrderResponse.Customer(o.getCustomerName(), o.getCustomerTaxId(), o.getCustomerPhone(), o.getCustomerEmail()),
                items,
                o.getDeliveryMethod() == null ? null : o.getDeliveryMethod().name(),
                o.getShippingAddress() != null ? o.getShippingAddress() : "Retiro en planta, Pilahuín",
                o.getAdministrativeNotes() == null ? "" : o.getAdministrativeNotes(),
                o.getCreatedAt(), o.getUpdatedAt());
    }

    private static ManagedOrderResponse.Item toItem(OrderItem i) {
        String productId = i.getProductVariant() != null && i.getProductVariant().getProduct() != null
                ? i.getProductVariant().getProduct().getId().toString() : null;
        String variantId = i.getProductVariant() != null ? i.getProductVariant().getId().toString() : null;
        String name = i.getPresentationSnapshot() == null || i.getPresentationSnapshot().isBlank()
                ? i.getProductNameSnapshot()
                : i.getProductNameSnapshot() + " · " + i.getPresentationSnapshot();
        return new ManagedOrderResponse.Item(productId, variantId, name, i.getQuantity(), i.getUnitPrice());
    }
}
