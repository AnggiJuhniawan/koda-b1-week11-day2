package com.koda.kodastore.reservation.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodastore.reservation.models.ReservationExtension;

public interface ExtensionRepository extends JpaRepository<ReservationExtension, Long> {
    Optional<ReservationExtension> findByReservationId(long reservationId);
}
