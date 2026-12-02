package com.conlact.conlact_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Libera periódicamente las reservas de stock vencidas y cancela los pedidos pendientes asociados. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderReservationExpirationJob {

    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${app.orders.expiration-check-ms:60000}", initialDelay = 30000)
    public void releaseExpired() {
        try {
            int released = orderService.releaseExpiredReservations();
            if (released > 0) {
                log.info("Reservas vencidas liberadas: {}", released);
            }
        } catch (Exception ex) {
            log.error("Falló la liberación de reservas vencidas: {}", ex.getMessage(), ex);
        }
    }
}
