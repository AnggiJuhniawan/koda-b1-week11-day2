package com.koda.kodastore.reservation.services;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodastore.reservation.dtos.ExtensionRequest;
import com.koda.kodastore.reservation.dtos.ExtensionResponse;
import com.koda.kodastore.reservation.dtos.RejectExtensionRequest;
import com.koda.kodastore.reservation.events.ReservationExtensionDecided;
import com.koda.kodastore.reservation.exception.ExtensionConflictException;
import com.koda.kodastore.reservation.exception.ExtensionNotFoundException;
import com.koda.kodastore.reservation.exception.ReservationNotFoundException;
import com.koda.kodastore.reservation.models.ReservationExtension;
import com.koda.kodastore.reservation.models.StockReservation;
import com.koda.kodastore.reservation.repositories.ExtensionRepository;
import com.koda.kodastore.reservation.repositories.ReservationRepository;
import com.koda.kodastore.reservation.security.CurrentAccount;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationExtensionService {
    private static final Duration EXTENSION_TIME = Duration.ofMinutes(5);
    private final ReservationRepository reservationRepository;
    private final ExtensionRepository extensionRepository;
    private final CurrentAccount currentAccount;
    private final ApplicationEventPublisher publisher;

    // Method Helper
    // lockReservation()
    private StockReservation lockReservation(long reservationid) {
        return reservationRepository.lockById(reservationid)
                .orElseThrow(ReservationNotFoundException::new);
    }

    // requireActive()
    private void requireActive(StockReservation reservation, Instant now) {
        if (!reservation.isActiveAt(now)) {
            throw new ExtensionConflictException(
                    "Reservasi sudah tidak aktif atau kedaluwarsa");
        }
    }

    // requirePending()
    private ReservationExtension requirePending(long reservationId) {
        var extension = extensionRepository
                .findByReservationId(reservationId)
                .orElseThrow(ExtensionNotFoundException::new);
        if (!extension.isPending()) {
            throw new ExtensionConflictException(
                    "Pengajuan sudah memiliki status akhir");
        }
        return extension;
    }

    // requireDifferentActor()
    private void requireDifferentActor(ReservationExtension extension, long adminId) {
        if (extension.getRequestedBy() == adminId) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Tidak dapat memutuskan pengajuan sendiri");
        }
    }

    // submit()
    @PreAuthorize("hasRole('CUSTOMER')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExtensionResponse submit(long reservationId, ExtensionRequest request) {
        long customerId = currentAccount.requireAny("CUSTOMER");
        var reservation = lockReservation(reservationId);
        if (reservation.getOwnerId() != customerId) {
            throw new ReservationNotFoundException();
        }
        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MILLIS);
        requireActive(reservation, now);

        if (extensionRepository.findByReservationId(reservationId).isPresent()) {
            throw new ExtensionConflictException(
                    "Reservasi ini sudah memiliki pengajuan");
        }
        var extension = new ReservationExtension(
                reservationId,
                customerId,
                request.reason().strip(), now, reservation.getExpiresAt());
        var saved = extensionRepository.saveAndFlush(extension);
        return ExtensionResponse.from(saved, reservation);
    }

    // reject()
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'SUPER_ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExtensionResponse reject(long reservationId, RejectExtensionRequest request) {
        long adminId = currentAccount.requireAny(
                "STORE_ADMIN", "SUPER_ADMIN");
        var reservation = lockReservation(reservationId);
        var extension = requirePending(reservationId);
        requireDifferentActor(extension, adminId);

        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MILLIS);
        requireActive(reservation, now);
        extension.reject(adminId, now, request.reason().strip());
        publishDecision(extension);
        return ExtensionResponse.from(extension, reservation);
    }

    private void publishDecision(ReservationExtension extension) {
        String eventId = "EVT-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase(Locale.ROOT);

        var event = new ReservationExtensionDecided(
                eventId,
                extension.getId(),
                extension.getReservationId(),
                extension.getRequestedBy(),
                extension.getStatus());
        publisher.publishEvent(event);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @Transactional(readOnly = true)
    public ExtensionResponse findMine(long reservationId) {
        long customerId = currentAccount.requireAny("CUSTOMER");
        var reservation = reservationRepository.findByIdAndOwnerId(reservationId, customerId)
                .orElseThrow(ReservationNotFoundException::new);
        var extension = extensionRepository.findByReservationId(reservationId)
                .orElseThrow(ExtensionNotFoundException::new);
        return ExtensionResponse.from(extension, reservation);
    }

    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'SUPER_ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExtensionResponse approve(long reservationId) {
        long adminId = currentAccount.requireAny(
                "STORE_ADMIN",
                "SUPER_ADMIN");
        var reservation = lockReservation(reservationId);
        var extension = requirePending(reservationId);
        requireDifferentActor(extension, adminId);
        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MILLIS);
        requireActive(reservation, now);
        reservation.extend(EXTENSION_TIME, now);
        extension.approve(
                adminId,
                now,
                reservation.getExpiresAt());
        publishDecision(extension);
        return ExtensionResponse.from(extension, reservation);
    }
}
