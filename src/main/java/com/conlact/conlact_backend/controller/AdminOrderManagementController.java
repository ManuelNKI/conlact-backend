package com.conlact.conlact_backend.controller;

import com.conlact.conlact_backend.dto.order.ManagedOrderDetail;
import com.conlact.conlact_backend.dto.order.ManagedOrderPage;
import com.conlact.conlact_backend.service.OrderManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping({"/api/admin/pedidos", "/api/admin/orders"})
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminOrderManagementController {

    private final OrderManagementService orderManagementService;

    @GetMapping("/gestion")
    public ResponseEntity<ManagedOrderPage> list(
            @RequestParam(name = "estado", required = false) String status,
            @RequestParam(name = "q", required = false) String search,
            @RequestParam(name = "page", defaultValue = "1") int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(orderManagementService.list(status, search, page));
    }

    @GetMapping("/{id}/detalle")
    public ResponseEntity<ManagedOrderDetail> detail(@PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orderManagementService.detail(id));
    }
}
