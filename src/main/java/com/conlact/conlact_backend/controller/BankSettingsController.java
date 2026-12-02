package com.conlact.conlact_backend.controller;

import com.conlact.conlact_backend.dto.order.BankSettingsDto;
import com.conlact.conlact_backend.service.BankSettingsService;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/api/pedidos/banco", "/api/orders/bank"})
@RequiredArgsConstructor
public class BankSettingsController {

    private final BankSettingsService bankSettingsService;

    @GetMapping
    public ResponseEntity<BankSettingsDto> get() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(bankSettingsService.get());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BankSettingsDto> save(@RequestBody Map<String, Object> body) {
        BankSettingsDto saved = bankSettingsService.save(
                text(body.get("tipo")), text(body.get("titular")), text(body.get("cuenta")), text(body.get("identificacion")));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(saved);
    }

    private static String text(Object value) {
        return value instanceof String s ? s : null;
    }
}
