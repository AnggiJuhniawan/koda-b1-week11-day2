package com.koda.kodastore.reservation.dtos;

import java.time.Instant;

import com.koda.kodastore.reservation.models.ExtensionStatus;
import com.koda.kodastore.reservation.models.ReservationExtension;
import com.koda.kodastore.reservation.models.ReservationStatus;
import com.koda.kodastore.reservation.models.StockReservation;

public record ExtensionResponse(
        long id,
        long reservationId,
        long requestedBy,
        String requestReason,
        ExtensionStatus status,
        Instant requestedAt,
        Long decidedBy,
        Instant decidedAt,
        String rejectionReason,
        Instant originalExpiresAt,
        Instant approvedExpiresAt,
        ReservationStatus reservationStatus,
        Instant expiresAt) {
    public static ExtensionResponse from(
            ReservationExtension extension,
            StockReservation reservation) {
        return new ExtensionResponse(
                extension.getId(),
                extension.getReservationId(),
                extension.getRequestedBy(),
                extension.getRequestReason(),
                extension.getStatus(),
                extension.getRequestedAt(),
                extension.getDecidedBy(),
                extension.getDecidedAt(),
                extension.getRejectionReason(),
                extension.getOriginalExpiresAt(),
                extension.getApprovedExpiresAt(),
                reservation.getStatus(),
                reservation.getExpiresAt());
    }
}
