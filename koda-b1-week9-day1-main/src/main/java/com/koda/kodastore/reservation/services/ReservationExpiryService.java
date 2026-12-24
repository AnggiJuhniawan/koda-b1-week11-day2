package com.koda.kodastore.reservation.services;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodastore.reservation.repositories.ExtensionRepository;
import com.koda.kodastore.reservation.repositories.ReservationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReservationExpiryService {
    private final ReservationRepository reservationRepository;
    private final StockService stockService;
    private final ExtensionRepository extensions;

    // @Transactional(propagation = Propagation.REQUIRES_NEW)
    // public boolean expireOne(long id) {
    // var row = reservationRepository.lockById(id).orElse(null);
    // if (row == null || !row.expireIfDue(Instant.now())) {
    // return false;
    // }
    // stockService.restore(row.getProductId(), row.getQuantity());
    // return true;
    // }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean expireOne(long id) {
        var reservation = reservationRepository
                .lockById(id)
                .orElse(null);

        if (reservation == null) {
            return false;
        }

        if (!reservation.expireIfDue(Instant.now())) {
            return false;
        }

        stockService.restore(
                reservation.getProductId(),
                reservation.getQuantity());

        extensions.findByReservationId(id)
                .ifPresent(extension -> {
                    if (extension.expiredIfPending()) {
                        log.info(
                                "EXTENSION_EXPIRED reservation={}",
                                id);
                    }
                });

        return true;
    }
}
