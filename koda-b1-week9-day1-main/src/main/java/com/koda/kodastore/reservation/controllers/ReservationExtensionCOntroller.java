package com.koda.kodastore.reservation.controllers;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodastore.reservation.dtos.ExtensionRequest;
import com.koda.kodastore.reservation.dtos.ExtensionResponse;
import com.koda.kodastore.reservation.dtos.RejectExtensionRequest;
import com.koda.kodastore.reservation.services.ReservationExtensionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("api/v1/reservations/{reservationsId}/extension")
@RequiredArgsConstructor
public class ReservationExtensionCOntroller {
    private final ReservationExtensionService services;

    @PostMapping
    public ResponseEntity<ExtensionResponse> submit(
            @PathVariable("reservationId") @Positive long reservationId,
            @Valid @RequestBody ExtensionRequest request) {
        var result = services.submit(reservationId, request);
        URI location = URI.create(
                "/api/v1/reservations/"
                        + reservationId
                        + "/extension");
        return ResponseEntity.created(location)
                .body(result);
    }

    @GetMapping
    public ResponseEntity<ExtensionResponse> findMine(
            @PathVariable("reservationId") @Positive long reservationId) {
        return ResponseEntity.ok(services.findMine(reservationId));
    }

    @PostMapping("/approve")
    public ResponseEntity<ExtensionResponse> approve(
            @PathVariable("reservationId") @Positive long reservationId) {
        return ResponseEntity.ok(services.approve(reservationId));
    }

    @PostMapping("/reject")
    public ResponseEntity<ExtensionResponse> reject(
            @PathVariable("reservationId") @Positive long reservationId,
            @Valid @RequestBody RejectExtensionRequest request) {
        return ResponseEntity.ok(services.reject(reservationId, request));
    }
}
