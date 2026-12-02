package com.conlact.conlact_backend.repository;

import com.conlact.conlact_backend.entity.Order;
import com.conlact.conlact_backend.entity.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    Optional<Order> findByOrderNumber(Long orderNumber);
    Optional<Order> findByIdempotencyKey(String idempotencyKey);
    // La columna es un enum de Postgres: se castea explícitamente (una consulta derivada compara enum con varchar y falla).
    @Query(value = "SELECT * FROM public.orders WHERE status = CAST(:status AS text)::order_status ORDER BY created_at DESC", nativeQuery = true)
    List<Order> findByStatusNative(@Param("status") String status);

    default List<Order> findByStatusOrderByCreatedAtDesc(OrderStatus status) {
        return findByStatusNative(status.name());
    }
    List<Order> findAllByOrderByCreatedAtDesc();
}
