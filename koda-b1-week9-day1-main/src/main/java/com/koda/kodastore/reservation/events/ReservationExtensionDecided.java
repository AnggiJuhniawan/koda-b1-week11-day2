package com.koda.kodastore.reservation.events;

import com.koda.kodastore.reservation.models.ExtensionStatus;

public record ReservationExtensionDecided(
                String eventId,
                long extensionId,
                long reservationId,
                long ownerId,
                ExtensionStatus status) {
}
