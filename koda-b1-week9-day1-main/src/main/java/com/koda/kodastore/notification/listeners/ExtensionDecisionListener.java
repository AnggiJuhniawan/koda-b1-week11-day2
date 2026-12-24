package com.koda.kodastore.notification.listeners;

import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.koda.kodastore.notification.dtos.NotificationRequest;
import com.koda.kodastore.notification.models.ReservationNotification;
import com.koda.kodastore.notification.repositories.ReservationNotificationRepository;
import com.koda.kodastore.notification.workers.NotificationWorker;
import com.koda.kodastore.reservation.events.ReservationExtensionDecided;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExtensionDecisionListener {

    private final ReservationNotificationRepository notifications;
    private final NotificationWorker worker;

    private NotificationRequest toRequest(
            ReservationExtensionDecided event) {
        String template = switch (event.status()) {
            case APPROVED ->
                "RESERVATION_EXTENSION_APPROVED";
            case REJECTED ->
                "RESERVATION_EXTENSION_REJECTED";
            default -> throw new IllegalArgumentException(
                    "Status bukan keputusan approval");
        };

        return new NotificationRequest(
                event.eventId(),
                "USER-" + event.ownerId(),
                template);
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordPending(
            ReservationExtensionDecided event) {
        var notification = new ReservationNotification(
                event.reservationId(),
                toRequest(event));

        notifications.save(notification);

        log.info(
                "EXTENSION_NOTIFICATION_PENDING event={} extension={}",
                event.eventId(),
                event.extensionId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(
            ReservationExtensionDecided event) {
        log.info(
                "EXTENSION_COMMITTED event={} status={}",
                event.eventId(),
                event.status());

        try {
            worker.send(toRequest(event));
        } catch (TaskRejectedException ex) {
            log.error(
                    "SUBMIT_REJECTED event={} status=PENDING",
                    event.eventId());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void afterRollback(
            ReservationExtensionDecided event) {
        log.info(
                "EXTENSION_ROLLBACK event={}",
                event.eventId());
    }
}