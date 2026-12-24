package com.koda.kodastore.reservation.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reservation_extensions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReservationExtension {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_id", nullable = false, unique = true, updatable = false)
    private long reservationId;

    @Column(name = "requested_by", nullable = false, unique = true, updatable = false)
    private long requestedBy;

    @Column(name = "requested_at", nullable = false, unique = true, updatable = false)
    private Instant requestedAt;

    @Column(name = "request_reason", nullable = false, unique = true, updatable = false)
    private String requestReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ExtensionStatus status;

    @Column(name = "decided_by")
    private Long decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "original_expires_at", nullable = false, updatable = false)
    private Instant originalExpiresAt;

    @Column(name = "approved_expires_at")
    private Instant approvedExpiresAt;

    public ReservationExtension(
            long reservationId,
            long requestedBy,
            String requestReason,
            Instant requestedAt,
            Instant originalExpiresAt) {
        this.reservationId = reservationId;
        this.requestedBy = requestedBy;
        this.requestReason = requestReason;
        this.requestedAt = requestedAt;
        this.originalExpiresAt = originalExpiresAt;
        this.status = ExtensionStatus.PENDING;
    }

    public boolean isPending() {
        return status == ExtensionStatus.PENDING;
    }

    public void approve(long adminId, Instant now, Instant newDeadline) {
        if (!isPending()) {
            throw new IllegalStateException("Pengajuan sudah tidak PENDING");
        }

        if (requestedBy == adminId) {
            throw new IllegalStateException(
                    "Tidak dapat menyutujui pengajuan sneidir");
        }
        status = ExtensionStatus.APPROVED;
        decidedBy = adminId;
        decidedAt = now;
        approvedExpiresAt = newDeadline;
    }

    public void reject(long adminId, Instant now, String reason) {
        if (!isPending()) {
            throw new IllegalStateException(
                    "Pengajuan sudah tidak PENDING");
        }

        if (requestedBy == adminId) {
            throw new IllegalStateException(
                    "Tidak dapat memutuskan pengajuan sendiri");
        }
        status = ExtensionStatus.REJECTED;
        decidedBy = adminId;
        decidedAt = now;
        rejectionReason = reason;
    }

    public boolean expiredIfPending() {
        if (!isPending()) {
            return false;
        }
        status = ExtensionStatus.EXPIRED;
        return true;
    }
}
